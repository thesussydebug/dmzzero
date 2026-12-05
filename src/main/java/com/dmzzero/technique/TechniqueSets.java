package com.dmzzero.technique;

import com.dmzzero.DMZZero;
import com.dmzzero.ZeroConfig;
import com.dmzzero.kishare.TossMath;
import com.dmzzero.network.TechniqueSetsS2C;
import com.dmzzero.network.ZeroNetwork;
import com.dragonminez.common.config.ConfigManager;
import com.dragonminez.common.network.NetworkHandler;
import com.dragonminez.common.network.S2C.ProgressionSyncS2C;
import com.dragonminez.common.stats.StatsCapability;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.stats.StatsProvider;
import com.dragonminez.common.stats.techniques.ReviveTechniqueData;
import com.dragonminez.common.stats.techniques.Techniques;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.function.BiFunction;

// named sets of what's in your technique slots: /dmzzero techniques, or the key that sends "next". a set follows dmz's own
// equip rules (unlocked, allowed for the race, the revive and form slots stay) and overhaul's limits
@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID)
public final class TechniqueSets {
    private static final String K = "message.dmzzero.techniques.";
    private static final long ASK_TICKS = 4;
    private static final Set<String> CHANGES = Set.of("saved", "used", "renamed", "deleted");
    private static final TossMath.Cooldowns WAITS = new TossMath.Cooldowns();
    private static final TossMath.Cooldowns ASKS = new TossMath.Cooldowns();
    private static Rules testRules;

    private TechniqueSets() {
    }

    /** What the server allows: the feature at all, sets per character, and seconds between two switches. */
    public record Rules(boolean on, int max, int waitSeconds) {
    }

    public enum Action {
        SAVE, USE, RENAME, DELETE
    }

    private record Answer(String code, Component line) {
    }

    private static Rules rules() {
        return testRules != null ? testRules : new Rules(ZeroConfig.SERVER.techniqueSets.get(),
                ZeroConfig.SERVER.techniqueSetMax.get(), ZeroConfig.SERVER.techniqueSetSeconds.get());
    }

    /** Self-test only: rules kept in memory, since Forge reloads a written server.toml mid-test. Null goes back to the config. */
    public static void setTestRules(Rules rules) {
        testRules = rules;
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("dmzzero").then(Commands.literal("techniques")
                .executes(ctx -> list(ctx.getSource().getPlayerOrException()))
                .then(Commands.literal("next").executes(ctx -> code(next(ctx.getSource().getPlayerOrException()), "used")))
                .then(Commands.literal("save").then(Commands.argument("name", StringArgumentType.word())
                        .executes(ctx -> code(save(ctx.getSource().getPlayerOrException(), StringArgumentType.getString(ctx, "name")), "saved"))))
                .then(named("use", "used", TechniqueSets::use))
                .then(Commands.literal("rename").then(savedName().then(Commands.argument("new", StringArgumentType.word())
                        .executes(ctx -> code(rename(ctx.getSource().getPlayerOrException(), name(ctx), StringArgumentType.getString(ctx, "new")), "renamed")))))
                .then(named("delete", "deleted", TechniqueSets::delete))));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> named(String literal, String done, BiFunction<ServerPlayer, String, String> run) {
        return Commands.literal(literal).then(savedName().executes(ctx -> code(run.apply(ctx.getSource().getPlayerOrException(), name(ctx)), done)));
    }

    private static RequiredArgumentBuilder<CommandSourceStack, String> savedName() {
        return Commands.argument("name", StringArgumentType.word())
                .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(TechniqueSetMath.names(persisted(ctx.getSource().getPlayerOrException())), builder));
    }

    private static String name(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        return StringArgumentType.getString(ctx, "name");
    }

    private static int code(String result, String done) {
        return done.equals(result) ? 1 : 0;
    }

    private static int list(ServerPlayer player) {
        List<String> names = TechniqueSetMath.names(persisted(player));
        if (!rules().on()) player.displayClientMessage(off().line(), false);
        else if (names.isEmpty()) player.displayClientMessage(none().line(), false);
        else player.displayClientMessage(done("list", "Technique sets: %s.", String.join(", ", names)).line(), false);
        return 1;
    }

    /** Saves what's in the slots now. Returns "saved", or why not: off, cannot, form, name, empty, full. */
    public static String save(ServerPlayer player, String name) {
        return tell(player, false, saving(player, name));
    }

    /** Switches to a saved set. Returns "used", or why not: off, cannot, form, charging, unknown, wait. */
    public static String use(ServerPlayer player, String name) {
        return tell(player, true, using(player, name));
    }

    /** The set after the one last used or saved. Returns what use does, or "none" with no sets saved. */
    public static String next(ServerPlayer player) {
        String name = TechniqueSetMath.next(persisted(player));
        if (name != null) return use(player, name);
        return tell(player, true, rules().on() ? none() : off());
    }

    public static String rename(ServerPlayer player, String from, String to) {
        return tell(player, false, renaming(player, from, to));
    }

    /** Returns "deleted", or "unknown". Allowed with the feature off, so nobody is stuck with their sets. */
    public static String delete(ServerPlayer player, String name) {
        return tell(player, false, deleting(player, name));
    }

    public static String request(ServerPlayer player, Action action, String name, String to) {
        long now = player.server.getTickCount();
        if (ASKS.remaining(player.getUUID(), now) > 0) return "too_soon";
        ASKS.start(player.getUUID(), now, ASK_TICKS);
        Answer answer = switch (action) {
            case SAVE -> saving(player, name);
            case USE -> using(player, name);
            case RENAME -> renaming(player, name, to);
            case DELETE -> deleting(player, name);
        };
        sync(player, answer.line());
        return answer.code();
    }

    private static Answer saving(ServerPlayer player, String name) {
        StatsData data = character(player);
        Rules rules = rules();
        if (!rules.on()) return off();
        if (data == null) return refused("cannot", "You can't do that right now.");
        Techniques techniques = data.getTechniques();
        if (techniques.isFormLoadoutActive()) return refused("form", "Your form holds its own techniques. Try again once it ends.");
        if (!TechniqueSetMath.validName(name)) return badName();
        String[] slots = techniques.getEquippedSlots();
        if (Arrays.stream(slots).allMatch(id -> id == null || id.isEmpty())) return refused("empty", "Equip a technique first.");
        CompoundTag persisted = persisted(player);
        if (!TechniqueSetMath.put(persisted, name, slots, rules.max())) {
            return refused("full", "You can keep %s sets. Delete one first.", rules.max());
        }
        TechniqueSetMath.used(persisted, name);
        keep(player, persisted);
        return done("saved", "Saved your technique set as %s.", name);
    }

    private static Answer using(ServerPlayer player, String name) {
        StatsData data = character(player);
        Rules rules = rules();
        if (!rules.on()) return off();
        if (data == null) return refused("cannot", "You can't do that right now.");
        Techniques techniques = data.getTechniques();
        if (techniques.isFormLoadoutActive()) return refused("form", "Your form holds its own techniques. Try again once it ends.");
        if (techniques.isTechniqueCharging() || techniques.isTechniqueChargeActive()) return refused("charging", "Finish your technique first.");
        CompoundTag persisted = persisted(player);
        String[] wanted = TechniqueSetMath.slots(persisted, name);
        if (wanted == null) return unknown(name);
        long now = player.server.getTickCount();
        if (WAITS.remaining(player.getUUID(), now) > 0) return refused("wait", "Wait a moment before switching again.");
        int missed = equip(data, wanted);
        WAITS.start(player.getUUID(), now, rules.waitSeconds() * 20L);
        TechniqueSetMath.used(persisted, name);
        keep(player, persisted);
        // what dmz sends after its own equip
        NetworkHandler.sendToPlayer(new ProgressionSyncS2C(player), player);
        if (missed == 0) return done("used", "Technique set: %s", name);
        return new Answer("used", line("used_some", ChatFormatting.GRAY, "Technique set: %s (%s couldn't be equipped)", name, missed));
    }

    private static Answer renaming(ServerPlayer player, String from, String to) {
        if (!rules().on()) return off();
        if (!TechniqueSetMath.validName(to)) return badName();
        CompoundTag persisted = persisted(player);
        if (TechniqueSetMath.slots(persisted, from) == null) return unknown(from);
        if (!from.equalsIgnoreCase(to) && TechniqueSetMath.slots(persisted, to) != null) {
            return refused("taken", "You already have a technique set called %s.", to);
        }
        String stored = TechniqueSetMath.rename(persisted, from, to);
        keep(player, persisted);
        return done("renamed", "Renamed the technique set %s to %s.", stored, to);
    }

    private static Answer deleting(ServerPlayer player, String name) {
        CompoundTag persisted = persisted(player);
        String stored = TechniqueSetMath.remove(persisted, name);
        if (stored == null) return unknown(name);
        keep(player, persisted);
        return done("deleted", "Deleted the technique set %s.", stored);
    }

    private static int equip(StatsData data, String[] wanted) {
        Techniques techniques = data.getTechniques();
        // dmz's live array: its own removeTechnique writes it the same way, and its equip method can't leave a slot empty
        String[] slots = techniques.getEquippedSlots();
        boolean[] fixed = new boolean[slots.length];
        for (int i = 0; i < slots.length; i++) fixed[i] = ReviveTechniqueData.isRevive(slots[i]);
        String race = data.getCharacter().getRaceName();
        boolean android = data.getStatus().isAndroidUpgraded();
        return TechniqueSetMath.apply(slots, wanted, fixed, (slot, id) -> techniques.getUnlockedTechniques().containsKey(id)
                && !ReviveTechniqueData.isRevive(id)
                && ConfigManager.getSkillsConfig().isSkillAllowedForRace(id, race, android)
                && !OverhaulEquipRules.blocks(techniques, slot, id));
    }

    // alive, playing and with a dmz character
    static StatsData character(ServerPlayer player) {
        if (!player.isAlive() || player.isSpectator()) return null;
        StatsData data = StatsProvider.get(StatsCapability.INSTANCE, player).orElse(null);
        return data != null && data.getStatus().isHasCreatedCharacter() ? data : null;
    }

    private static CompoundTag persisted(ServerPlayer player) {
        return player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
    }

    private static void keep(ServerPlayer player, CompoundTag persisted) {
        player.getPersistentData().put(Player.PERSISTED_NBT_TAG, persisted);
    }

    private static void sync(ServerPlayer player, Component news) {
        ZeroNetwork.send(player, new TechniqueSetsS2C(TechniqueSetMath.shared(persisted(player)), news));
    }

    // the key's answers go over the hotbar, a command's into chat
    private static String tell(ServerPlayer player, boolean overHotbar, Answer answer) {
        player.displayClientMessage(answer.line(), overHotbar);
        if (CHANGES.contains(answer.code())) sync(player, Component.empty());
        return answer.code();
    }

    private static Answer done(String code, String english, Object... args) {
        return new Answer(code, line(code, ChatFormatting.GRAY, english, args));
    }

    private static Answer refused(String code, String english, Object... args) {
        return new Answer(code, line(code, ChatFormatting.RED, english, args));
    }

    private static Component line(String key, ChatFormatting color, String english, Object... args) {
        return Component.translatableWithFallback(K + key, english, args).withStyle(color);
    }

    private static Answer off() {
        return refused("off", "Technique sets are turned off on this server.");
    }

    private static Answer none() {
        return refused("none", "No technique sets yet. Save one under Technique Sets in the Skills menu, or with /dmzzero techniques save <name>.");
    }

    private static Answer unknown(String name) {
        return refused("unknown", "You have no technique set called %s.", name);
    }

    private static Answer badName() {
        return refused("name", "A set's name is up to %s characters: A to Z, 0 to 9, _ - . or +.", TechniqueSetMath.MAX_NAME);
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) sync(player, Component.empty());
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        WAITS.clear();
        ASKS.clear();
        testRules = null;
    }
}
