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

@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID)
public final class BattleCries {
    private static final String K = "message.dmzzero.cries.";
    private static final int MIN_MS_BETWEEN_SAVES = 1000;
    private static final Set<String> GREAT_APE_ONLY = Set.copyOf(Arrays.asList(Techniques.OOZARU_LOADOUT));
    private static final TossMath.Cooldowns WAITS = new TossMath.Cooldowns();
    private static Rules testRules;

    private BattleCries() {
    }

    public record Rules(boolean on, int waitMs) {
    }

    private static Rules rules() {
        return testRules != null ? testRules : new Rules(ZeroConfig.SERVER.battleCries.get(), MIN_MS_BETWEEN_SAVES);
    }

    public static void setTestRules(Rules rules) {
        testRules = rules;
    }

    public static String of(ServerPlayer player, String techniqueId) {
        if (techniqueId == null || !rules().on()) return null;
        StatsData data = stats(player);
        return data != null && has(data, techniqueId) ? BattleCryMath.cry(persisted(player), techniqueId) : null;
    }

    public static String request(ServerPlayer player, List<BattleCryMath.Change> changes) {
        Rules rules = rules();
        long now = Util.getMillis();
        if (WAITS.remaining(player.getUUID(), now) > 0) return "wait";
        WAITS.start(player.getUUID(), now, rules.waitMs());
        String result = save(player, changes, rules);
        sync(player);
        return result;
    }

    private static String save(ServerPlayer player, List<BattleCryMath.Change> changes, Rules rules) {
        if (!rules.on()) return refuse(player, "off");
        StatsData data = stats(player);
        if (data == null || !data.getStatus().isHasCreatedCharacter()) return refuse(player, "cannot");
        CompoundTag persisted = persisted(player);
        BattleCryMath.Saved saved = BattleCryMath.apply(BattleCryMath.read(persisted), changes, id -> has(data, id), GREAT_APE_ONLY::contains);
        if (saved.refusal() != null) refuse(player, saved.refusal());
        if (saved.changed().isEmpty()) return saved.result();
        BattleCryMath.write(persisted, saved.cries());
        player.getPersistentData().put(Player.PERSISTED_NBT_TAG, persisted);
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
