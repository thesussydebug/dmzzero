package com.dmzzero.chamber;

import com.dmzzero.DMZZero;
import com.dmzzero.ZeroConfig;
import com.dmzzero.ZeroWishes;
import com.dmzzero.command.ZeroCommand;
import com.dmzzero.kishare.TossMath;
import com.dmzzero.network.ChamberClockS2C;
import com.dmzzero.network.ZeroNetwork;
import com.dmzzero.realm.NullRealm;
import com.dmzzero.status.TickCost;
import com.dragonminez.server.world.dimension.HTCDimension;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.ChatFormatting;
import net.minecraft.SharedConstants;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityTravelToDimensionEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.function.Consumer;

@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID)
public final class ChamberTime {
    private static final int COST = TickCost.id("world.timeChamber");
    static final String ROOT = "dmzzero";
    static final String USED = "chamberTicks";
    static final String WISHED = "chamberWishedDays";
    static final String BACK = "chamberReturn";
    private static final String BACK_DIMENSION = "dim";
    private static final String BACK_X = "x";
    private static final String BACK_Y = "y";
    private static final String BACK_Z = "z";
    private static final int STEP = 20;
    private static final TossMath.Cooldowns REFUSALS = new TossMath.Cooldowns();
    private static int sentOut;
    private static int refused;

    private ChamberTime() {
    }

    private record WayBack(ServerLevel level, double x, double y, double z) {
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        long start = TickCost.start();
        playerTick(event);
        TickCost.add(COST, start);
    }

    private static void playerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer p) || p instanceof FakePlayer) return;
        if (p.tickCount % STEP != 0 || !ChamberDepths.inChamber(p)) return;
        step(p, STEP);
    }

    static boolean clockRunsFor(ServerPlayer p) {
        return !p.isCreative() && !p.isSpectator();
    }

    public static void step(ServerPlayer p, int ticks) {
        long limit = limit(p);
        if (limit == TimeLimit.NO_LIMIT || !clockRunsFor(p)) return;
        long usedSoFar = persisted(p).getCompound(ROOT).getLong(USED);
        long before = TimeLimit.left(limit, usedSoFar);
        long used = Math.max(0, usedSoFar) + ticks;
        editRoot(p, root -> root.putLong(USED, used));
        long after = TimeLimit.left(limit, used);
        if (after <= 0) {
            sendOut(p);
            return;
        }
        ZeroNetwork.send(p, new ChamberClockS2C(after));
        if (TimeLimit.warning(before, after) > 0) {
            p.sendSystemMessage(Component.translatableWithFallback("message.dmzzero.chamber.left", "%s left in the Time Chamber.", time(after))
                    .withStyle(ChatFormatting.GOLD));
        }
    }

    public static long limit(Player p) {
        return TimeLimit.limit(ZeroConfig.SERVER.chamberLimitDays.get(), persisted(p).getCompound(ROOT).getInt(WISHED));
    }

    public static long used(CompoundTag persisted) {
        return Math.max(0, persisted.getCompound(ROOT).getLong(USED));
    }

    public static int wished(CompoundTag persisted) {
        return Math.max(0, persisted.getCompound(ROOT).getInt(WISHED));
    }

    public static long left(Player p) {
        return TimeLimit.left(limit(p), used(persisted(p)));
    }

    public static boolean timeUp(ServerPlayer p) {
        return clockRunsFor(p) && TimeLimit.out(limit(p), used(persisted(p)));
    }

    @SubscribeEvent
    public static void onTravel(EntityTravelToDimensionEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || !event.getDimension().equals(HTCDimension.HTC_KEY) || ChamberDepths.inChamber(p)) return;
        if (timeUp(p)) {
            event.setCanceled(true);
            refuseTheDoor(p);
            return;
        }
        if (!NullRealm.in(p)) rememberWayBack(p);
    }

    private static void refuseTheDoor(ServerPlayer p) {
        long now = p.server.getTickCount();
        if (REFUSALS.remaining(p.getUUID(), now) > 0) return;
        REFUSALS.start(p.getUUID(), now, SharedConstants.TICKS_PER_SECOND);
        refused++;
        p.sendSystemMessage(withWishHint(Component.translatableWithFallback("message.dmzzero.chamber.refused",
                "The Time Chamber's door won't open for you anymore.")).withStyle(ChatFormatting.RED));
    }

    private static MutableComponent withWishHint(MutableComponent line) {
        if (!ZeroWishes.offered(ChamberWish.NAME)) return line;
        return line.append(" ").append(Component.translatableWithFallback("message.dmzzero.chamber.wish_hint",
                "A wish to the dragon could open it again."));
    }

    private static void rememberWayBack(ServerPlayer p) {
        CompoundTag back = new CompoundTag();
        back.putString(BACK_DIMENSION, p.level().dimension().location().toString());
        back.putDouble(BACK_X, p.getX());
        back.putDouble(BACK_Y, p.getY());
        back.putDouble(BACK_Z, p.getZ());
        editRoot(p, root -> root.put(BACK, back));
    }

    @SubscribeEvent
    public static void onEnter(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || !event.getTo().equals(HTCDimension.HTC_KEY) || !clockRunsFor(p)) return;
        long left = left(p);
        if (left == TimeLimit.NO_LIMIT) return;
        p.sendSystemMessage(Component.translatableWithFallback("message.dmzzero.chamber.enter", "You have %s in the Time Chamber.", time(left))
                .withStyle(ChatFormatting.AQUA));
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        REFUSALS.clear();
    }

    static void sendOut(ServerPlayer p) {
        WayBack back = wayBack(p);
        p.teleportTo(back.level(), back.x(), back.y(), back.z(), p.getYRot(), p.getXRot());
        sentOut++;
        p.sendSystemMessage(withWishHint(Component.translatableWithFallback("message.dmzzero.chamber.up",
                "Your time in the Time Chamber is up, and the door closes behind you.")).withStyle(ChatFormatting.GOLD));
        DMZZero.LOG.info("{} used up their time in the Time Chamber", p.getGameProfile().getName());
    }

    private static WayBack wayBack(ServerPlayer p) {
        CompoundTag back = persisted(p).getCompound(ROOT).getCompound(BACK);
        ResourceLocation id = ResourceLocation.tryParse(back.getString(BACK_DIMENSION));
        ServerLevel level = id == null ? null : p.server.getLevel(ResourceKey.create(Registries.DIMENSION, id));
        if (level != null && !level.dimension().equals(HTCDimension.HTC_KEY)) {
            return new WayBack(level, back.getDouble(BACK_X), back.getDouble(BACK_Y), back.getDouble(BACK_Z));
        }
        return worldSpawn(p);
    }

    private static WayBack worldSpawn(ServerPlayer p) {
        ServerLevel overworld = p.server.overworld();
        BlockPos top = overworld.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, overworld.getSharedSpawnPos());
        return new WayBack(overworld, top.getX() + 0.5, top.getY(), top.getZ() + 0.5);
    }

    public static int grant(ServerPlayer p) {
        int days = ZeroConfig.SERVER.chamberWishDays.get();
        addWishedDays(p, days);
        p.sendSystemMessage(Component.translatableWithFallback("message.dmzzero.chamber.wished",
                "The Time Chamber's door will open for you for another %s.", time(days * TimeLimit.DAY)).withStyle(ChatFormatting.GOLD));
        return days;
    }

    private static void addWishedDays(Player p, int days) {
        editRoot(p, root -> root.putInt(WISHED, Math.max(0, root.getInt(WISHED)) + days));
    }

    public static void reset(Player p) {
        editRoot(p, root -> root.remove(USED));
    }

    public static Component time(long ticks) {
        long[] dh = TimeLimit.daysHours(ticks);
        Component days = dh[0] == 1 ? Component.translatableWithFallback("time.dmzzero.day", "1 day")
                : Component.translatableWithFallback("time.dmzzero.days", "%s days", dh[0]);
        Component hours = dh[1] == 1 ? Component.translatableWithFallback("time.dmzzero.hour", "1 hour")
                : Component.translatableWithFallback("time.dmzzero.hours", "%s hours", dh[1]);
        if (dh[0] > 0 && dh[1] > 0) return Component.translatableWithFallback("time.dmzzero.days_hours", "%s %s", days, hours);
        if (dh[0] > 0) return days;
        if (dh[1] > 0) return hours;
        return Component.translatableWithFallback("time.dmzzero.under_hour", "under an hour");
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        register(event.getDispatcher());
    }

    static void register(CommandDispatcher<CommandSourceStack> d) {
        d.register(ZeroCommand.root().then(ZeroCommand.CHAMBER.node()
                .executes(c -> show(c.getSource(), c.getSource().getPlayerOrException()))
                .then(Commands.literal("wish").requires(ZeroCommand.CHAMBER_OPS::allowed)
                        .executes(c -> grant(c.getSource().getPlayerOrException())))
                .then(Commands.argument("player", EntityArgument.player()).requires(ZeroCommand.CHAMBER_OPS::allowed)
                        .executes(c -> show(c.getSource(), EntityArgument.getPlayer(c, "player")))
                        .then(Commands.literal("reset").executes(ChamberTime::resetFromCommand))
                        .then(Commands.literal("add").then(Commands.argument("days", IntegerArgumentType.integer(1, 1000))
                                .executes(ChamberTime::addFromCommand))))));
    }

    private static int resetFromCommand(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ServerPlayer target = EntityArgument.getPlayer(c, "player");
        reset(target);
        c.getSource().sendSuccess(() -> Component.translatableWithFallback("message.dmzzero.chamber.reset",
                "%s's Time Chamber time has been reset.", target.getGameProfile().getName()), true);
        return 1;
    }

    private static int addFromCommand(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ServerPlayer target = EntityArgument.getPlayer(c, "player");
        int days = IntegerArgumentType.getInteger(c, "days");
        addWishedDays(target, days);
        c.getSource().sendSuccess(() -> Component.translatableWithFallback("message.dmzzero.chamber.added",
                "Gave %s another %s in the Time Chamber.", target.getGameProfile().getName(), time(days * TimeLimit.DAY)), true);
        return days;
    }

    static int show(CommandSourceStack source, ServerPlayer p) {
        long limit = limit(p);
        String name = p.getGameProfile().getName();
        if (limit == TimeLimit.NO_LIMIT) {
            source.sendSuccess(() -> Component.translatableWithFallback("message.dmzzero.chamber.unlimited",
                    "%s: no limit on time in the Time Chamber.", name), false);
            return 0;
        }
        long left = TimeLimit.left(limit, used(persisted(p)));
        int wished = wished(persisted(p));
        source.sendSuccess(() -> Component.translatableWithFallback("message.dmzzero.chamber.status",
                "%s: %s left in the Time Chamber, of %s (%s from wishes).", name, time(left), time(limit), wished > 0
                        ? time(wished * TimeLimit.DAY)
                        : Component.translatableWithFallback("message.dmzzero.chamber.no_wishes", "none")), false);
        return (int) Math.min(Integer.MAX_VALUE, left / SharedConstants.TICKS_PER_SECOND);
    }

    static CompoundTag persisted(Player p) {
        return p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
    }

    static void save(Player p, CompoundTag persisted) {
        p.getPersistentData().put(Player.PERSISTED_NBT_TAG, persisted);
    }

    private static void editRoot(Player p, Consumer<CompoundTag> edit) {
        CompoundTag persisted = persisted(p);
        CompoundTag root = persisted.getCompound(ROOT);
        edit.accept(root);
        persisted.put(ROOT, root);
        save(p, persisted);
    }

    public static int sentOut() {
        return sentOut;
    }

    public static int refused() {
        return refused;
    }

    public static ResourceKey<Level> chamber() {
        return HTCDimension.HTC_KEY;
    }
}
