package com.dmzzero.callout;

import com.dmzzero.DMZZero;
import com.dmzzero.ZeroConfig;
import com.dmzzero.kishare.TossMath;
import com.dmzzero.network.BattleCriesS2C;
import com.dmzzero.network.ZeroNetwork;
import com.dragonminez.common.stats.StatsCapability;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.stats.StatsProvider;
import com.dragonminez.common.stats.techniques.Techniques;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Arrays;
import java.util.List;
import java.util.Set;

// what each player wrote to shout for their techniques, kept with their character. TechniqueNames and StrikeCallouts send it
// in place of the name; everything else goes on reading the technique's real name
@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID)
public final class BattleCries {
    private static final String K = "message.dmzzero.cries.";
    // the screen sends everything it changed in one message, so a second one this soon isn't a person typing
    private static final int WAIT_MS = 1000;
    // dmz unlocks these only while you're a great ape
    private static final Set<String> LENT = Set.copyOf(Arrays.asList(Techniques.OOZARU_LOADOUT));
    private static final TossMath.Cooldowns WAITS = new TossMath.Cooldowns();
    private static Rules testRules;

    private BattleCries() {
    }

    /** What the server allows: the feature at all, and the milliseconds between two saves by one player. */
    public record Rules(boolean on, int waitMs) {
    }

    private static Rules rules() {
        return testRules != null ? testRules : new Rules(ZeroConfig.SERVER.battleCries.get(), WAIT_MS);
    }

    /** Self-test only: rules kept in memory, since Forge reloads a written server.toml mid-test. Null goes back to the config. */
    public static void setTestRules(Rules rules) {
        testRules = rules;
    }

    /** What this player shouts for a technique they have instead of its name, or null for the name. */
    public static String of(ServerPlayer player, String techniqueId) {
        if (techniqueId == null || !rules().on()) return null;
        StatsData data = stats(player);
        return data != null && has(data, techniqueId) ? BattleCryMath.cry(persisted(player), techniqueId) : null;
    }

    /** A player's changed cries from their screen. Returns "saved", or why not: wait, off, cannot, unknown, key, full, nothing. */
    public static String request(ServerPlayer player, List<BattleCryMath.Change> changes) {
        Rules rules = rules();
        long now = Util.getMillis();
        // no answer to this one, so a flood of requests gets nothing back
        if (WAITS.remaining(player.getUUID(), now) > 0) return "wait";
        WAITS.start(player.getUUID(), now, rules.waitMs());
        String result = save(player, changes, rules);
        // after a refusal too: the player's screen already shows what they typed
        sync(player);
        return result;
    }

    private static String save(ServerPlayer player, List<BattleCryMath.Change> changes, Rules rules) {
        if (!rules.on()) return refuse(player, "off");
        StatsData data = stats(player);
        if (data == null || !data.getStatus().isHasCreatedCharacter()) return refuse(player, "cannot");
        CompoundTag persisted = persisted(player);
        BattleCryMath.Saved saved = BattleCryMath.apply(BattleCryMath.read(persisted), changes, id -> has(data, id), LENT::contains);
        if (saved.refusal() != null) refuse(player, saved.refusal());
        if (saved.changed().isEmpty()) return saved.result();
        BattleCryMath.write(persisted, saved.cries());
        player.getPersistentData().put(Player.PERSISTED_NBT_TAG, persisted);
        // other players will read these, so they're in the log as chat is
        DMZZero.LOG.info("<{}> technique callouts: {}", player.getGameProfile().getName(), BattleCryMath.logLine(saved.changed()));
        return saved.result();
    }

    private static boolean has(StatsData data, String id) {
        return data.getTechniques().getUnlockedTechniques().get(id) != null;
    }

    private static StatsData stats(ServerPlayer player) {
        return StatsProvider.get(StatsCapability.INSTANCE, player).orElse(null);
    }

    private static CompoundTag persisted(ServerPlayer player) {
        return player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
    }

    private static void sync(ServerPlayer player) {
        ZeroNetwork.send(player, new BattleCriesS2C(BattleCryMath.read(persisted(player))));
    }

    private static String refuse(ServerPlayer player, String code) {
        String english = switch (code) {
            case "off" -> "Technique callouts are turned off on this server.";
            case "cannot" -> "Make your DragonMineZ character first.";
            case "key" -> "A technique callout can't be one of the game's own text names.";
            case "full" -> "You can't keep any more technique callouts.";
            default -> "You can only write a callout for a technique you have.";
        };
        player.displayClientMessage(Component.translatableWithFallback(K + code, english).withStyle(ChatFormatting.RED), true);
        return code;
    }

    // forge carries PlayerPersisted over death and dimension changes, and the client keeps what it was sent until it logs out
    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) sync(player);
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        WAITS.clear();
        testRules = null;
    }
}
