package com.dmzzero.heal;

import com.dmzzero.DMZZero;
import com.dmzzero.ZeroConfig;
import com.dmzzero.command.ZeroCommand;
import com.dmzzero.network.HealShowS2C;
import com.dmzzero.network.ZeroNetwork;
import com.dmzzero.realm.NullRealm;
import com.dmzzero.status.TickCost;
import com.dragonminez.common.init.entities.ki.AbstractKiProjectile;
import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.GameProfileArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ConcretePowderBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.TntBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.event.level.ExplosionEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.LongPredicate;

@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID)
public final class WorldHealing {
    private static final int COST = TickCost.id("world.healing");
    private static final int UNLOADED_RETRY_TICKS = 600;
    private static final int SHOW_SECONDS = 15;
    private static final int BLOCKED_RETRY_TICKS = 40;
    private static final int MIN_WAIT_BELOW = 5;
    private static final int DUE_CHECKED_PER_BLOCK = 4;
    private static final int MAX_BLOCKS_BELOW_FIRST = 64;
    private static final long NANOS_PER_MILLI = 1_000_000;
    private static final int POOF_ONE_IN = 3;
    private static final List<HealQueue.Entry> COLUMN = new ArrayList<>();
    private static long nanosThisTick;
    private static int busyThisTick;
    private static int busyLastTick = 1;
    private static long usualBlockNanos = 30_000;
    private static int recorded;
    private static int restored;
    private static int dropped;
    private static int belowWaits;
    private static final String FELL_FROM = "dmzzero_fell_from";
    private static final String FELL_IN = "dmzzero_fell_in";
    private static int fell;
    private static int landed;
    private static final Map<ResourceKey<Level>, Integer> REFUSED_WHILE_FULL = new HashMap<>();
    private static final Map<ResourceKey<Level>, Integer> LET_GO = new HashMap<>();
    private static boolean makeRoomOff;
    private static final Map<ResourceKey<Level>, Integer> GIVEN_UP = new HashMap<>();
    private static final Map<ResourceKey<Level>, Long> AT_WISH_RATE_UNTIL = new HashMap<>();
    private static int wishes;

    private WorldHealing() {
    }

    public static boolean willRecord(ServerLevel level, BlockPos pos, BlockState before, boolean kiBlast) {
        return heals(level, before, kiBlast) && room(level, pos.asLong());
    }

    public static boolean heals(ServerLevel level, BlockState before, boolean kiBlast) {
        if (!ZeroConfig.SERVER.healing.get()) return false;
        if (!(kiBlast ? ZeroConfig.SERVER.healKiBlasts.get() : ZeroConfig.SERVER.healImpacts.get())) return false;
        if (isNullRealmStage(level)) return false;
        return !before.isAir() && !before.hasBlockEntity() && !before.is(BlockTags.FIRE);
    }

    private static boolean isNullRealmStage(ServerLevel level) {
        return level.dimension().equals(NullRealm.KEY);
    }

    private static boolean room(ServerLevel level, long pos) {
        HealSave save = HealSave.get(level);
        HealQueue q = save.queue();
        int max = ZeroConfig.SERVER.healMaxBlocks.get();
        if (HealMath.room(q.pending(pos), q.size(), max)) return true;
        if (max <= 0 || makeRoomOff || !ZeroConfig.SERVER.healMakeRoom.get()) return false;
        letGo(level, save, HealMath.letGoBatch(max), pos);
        return HealMath.room(q.pending(pos), q.size(), max);
    }

    private static void letGo(ServerLevel level, HealSave save, int count, long near) {
        List<BlockPos> from = new ArrayList<>();
        from.add(BlockPos.of(near));
        for (ServerPlayer p : level.players()) from.add(p.blockPosition());
        long[] gone = save.queue().letGo(count, p -> nearest(from, p));
        for (long p : gone) save.waits().done(p);
        save.setDirty();
        if (LET_GO.merge(level.dimension(), gone.length, Integer::sum) == gone.length) {
            DMZZero.LOG.warn("World healing in {} is full ({} blocks, [world.healing] maxBlocks). The {} damaged blocks farthest from players were let go to make room; they stay as they are.",
                    level.dimension().location(), ZeroConfig.SERVER.healMaxBlocks.get(), gone.length);
        }
    }

    private static double nearest(List<BlockPos> from, long pos) {
        int x = BlockPos.getX(pos), z = BlockPos.getZ(pos);
        double best = Double.MAX_VALUE;
        for (BlockPos f : from) {
            double dx = x - f.getX(), dz = z - f.getZ();
            best = Math.min(best, dx * dx + dz * dz);
        }
        return best;
    }

    public static int letGo(ServerLevel level) {
        return LET_GO.getOrDefault(level.dimension(), 0);
    }

    public static void setMakeRoomOff(boolean off) {
        makeRoomOff = off;
    }

    public static void record(ServerLevel level, BlockPos pos, BlockState before, BlockState after, boolean kiBlast, UUID by) {
        if (before == after || !heals(level, before, kiBlast)) return;
        remember(level, pos, before, after, by);
    }

    public static boolean breakBlock(ServerLevel level, BlockPos pos, BlockState before, boolean kiBlast, ServerPlayer by) {
        boolean broken = AttachedBlocks.during(level, pos, before, kiBlast, by.getUUID(), () -> level.destroyBlock(pos, false, by));
        if (broken) record(level, pos, before, level.getBlockState(pos), kiBlast, by.getUUID());
        return broken;
    }

    public static void dropBlock(ServerLevel level, BlockPos pos, BlockState before, ServerPlayer by) {
        boolean heals = willRecord(level, pos, before, false);
        if (heals) record(level, pos, before, before.getFluidState().createLegacyBlock(), false, by.getUUID());
        FallingBlockEntity block = FallingBlockEntity.fall(level, pos, before);
        if (!heals) return;
        block.dropItem = false;
        block.disableDrop();
    }

    private static boolean remember(ServerLevel level, BlockPos pos, BlockState before, BlockState after, UUID by) {
        long p = pos.asLong();
        HealSave save = HealSave.get(level);
        if (!room(level, p)) {
            refuse(level);
            return false;
        }
        long due = HealMath.due(level.getGameTime(), ZeroConfig.SERVER.healMinutes.get());
        boolean waiting = save.queue().record(p, Block.getId(before), Block.getId(after), due, by);
        if (waiting) recorded++;
        save.setDirty();
        return waiting;
    }

    private static void refuse(ServerLevel level) {
        if (REFUSED_WHILE_FULL.merge(level.dimension(), 1, Integer::sum) == 1) {
            DMZZero.LOG.warn("World healing in {} is full ({} blocks, [world.healing] maxBlocks). New damage there won't heal, and ki attacks drop what they break.",
                    level.dimension().location(), ZeroConfig.SERVER.healMaxBlocks.get());
        }
    }

    public static int refused(ServerLevel level) {
        return REFUSED_WHILE_FULL.getOrDefault(level.dimension(), 0);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDetonate(ExplosionEvent.Detonate event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        Explosion explosion = event.getExplosion();
        if (!(explosion.getDirectSourceEntity() instanceof AbstractKiProjectile shot) || !explosion.interactsWithBlocks()) return;
        UUID by = HealBlame.playerBehind(shot);
        Iterator<BlockPos> it = event.getAffectedBlocks().iterator();
        while (it.hasNext()) {
            if (takeToHeal(level, it.next(), by)) it.remove();
        }
    }

    private static boolean takeToHeal(ServerLevel level, BlockPos pos, UUID by) {
        BlockState before = level.getBlockState(pos);
        if (before.getBlock() instanceof TntBlock || !heals(level, before, true)) return false;
        if (!room(level, pos.asLong())) {
            refuse(level);
            return false;
        }
        BlockState after = level.getFluidState(pos).createLegacyBlock();
        DoubleBlocks.takeOther(level, pos, before, true, by);
        if (!AttachedBlocks.during(level, pos, before, true, by, () -> level.setBlock(pos, after, Block.UPDATE_ALL))) return false;
        record(level, pos, before, after, true, by);
        return true;
    }

    @SubscribeEvent
    public static void onFallingJoin(EntityJoinLevelEvent event) {
        if (!(event.getEntity() instanceof FallingBlockEntity block) || !(event.getLevel() instanceof ServerLevel level)) return;
        if (!ZeroConfig.SERVER.healing.get() || !ZeroConfig.SERVER.healFallen.get()) return;
        CompoundTag tag = block.getPersistentData();
        if (tag.contains(FELL_FROM)) {
            if (!fellIn(tag, level)) becomeOrdinaryAfterPortal(block, tag);
            return;
        }
        if (event.loadedFromDisk() || isNullRealmStage(level)) return;
        goBackUpLater(level, block, tag);
    }

    private static void becomeOrdinaryAfterPortal(FallingBlockEntity block, CompoundTag tag) {
        block.dropItem = true;
        tag.remove(FELL_FROM);
        tag.remove(FELL_IN);
    }

    private static void goBackUpLater(ServerLevel level, FallingBlockEntity block, CompoundTag tag) {
        BlockPos from = block.blockPosition();
        BlockState state = block.getBlockState();
        HealQueue q = HealSave.get(level).queue();
        long below = from.below().asLong();
        boolean alreadyWaiting = q.pending(from.asLong());
        if (alreadyWaiting || !q.pending(below) || state.isAir() || state.hasBlockEntity()) return;
        BlockState left = level.getBlockState(from);
        UUID blamedForBlockBelow = q.ownerOf(below);
        if (!remember(level, from, state, left, blamedForBlockBelow)) return;
        landWithoutDrop(block);
        tag.putLong(FELL_FROM, from.asLong());
        tag.putString(FELL_IN, level.dimension().location().toString());
        fell++;
    }

    private static void landWithoutDrop(FallingBlockEntity block) {
        block.dropItem = false;
    }

    @SubscribeEvent
    public static void onFallingLeave(EntityLeaveLevelEvent event) {
        if (!(event.getEntity() instanceof FallingBlockEntity block) || !(event.getLevel() instanceof ServerLevel level)) return;
        CompoundTag tag = block.getPersistentData();
        Entity.RemovalReason why = block.getRemovalReason();
        if (!tag.contains(FELL_FROM) || !fellIn(tag, level) || why == null) return;
        boolean portal = why == Entity.RemovalReason.CHANGED_DIMENSION;
        if (!why.shouldDestroy() && !portal) return;
        HealSave save = HealSave.get(level);
        int state = Block.getId(block.getBlockState());
        BlockPos at = block.blockPosition();
        boolean landedAsBlock = !portal && level.getBlockState(at) == block.getBlockState();
        boolean holeHealsOverIt = landedAsBlock && !hardensInWater(block.getBlockState());
        boolean brokeInFall = !landedAsBlock && !portal;
        if (holeHealsOverIt && save.queue().landed(at.asLong(), state)) landed++;
        else if (!brokeInFall) save.queue().forget(tag.getLong(FELL_FROM), state);
        save.setDirty();
    }

    private static boolean hardensInWater(BlockState state) {
        return state.getBlock() instanceof ConcretePowderBlock;
    }

    private static boolean fellIn(CompoundTag tag, ServerLevel level) {
        return level.dimension().location().toString().equals(tag.getString(FELL_IN));
    }

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        long start = TickCost.start();
        levelTick(event);
        TickCost.add(COST, start);
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        AttachedBlocks.end();
        if (event.phase == TickEvent.Phase.START) splitTickBudget();
    }

    private static void splitTickBudget() {
        busyLastTick = Math.max(1, busyThisTick);
        busyThisTick = 0;
        nanosThisTick = 0;
    }

    private static void levelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.level instanceof ServerLevel level)) return;
        if (!ZeroConfig.SERVER.healing.get()) return;
        long now = level.getGameTime();
        if (HealSave.get(level).queue().nextDue() <= now) busyThisTick++;
        long budget = (long) (ZeroConfig.SERVER.healMillisPerTick.get() * NANOS_PER_MILLI);
        long start = System.nanoTime();
        tick(level, now, HealMath.allowance(budget, busyLastTick, nanosThisTick));
        nanosThisTick += System.nanoTime() - start;
    }

    public static int tick(ServerLevel level, long now) {
        return tick(level, now, Long.MAX_VALUE);
    }

    public static int tick(ServerLevel level, long now, long allowedNanos) {
        long start = System.nanoTime();
        HealSave save = HealSave.get(level);
        HealQueue q = save.queue();
        Long wishRateUntil = wishRateStillOn(level, q, now);
        if (q.nextDue() > now) return 0;
        int perTick = HealMath.rate(ZeroConfig.SERVER.healPerSecond.get(), ZeroConfig.SERVER.healWishPerSecond.get(), wishRateUntil != null);
        int before = q.size();
        int back = healDue(level, save, now, perTick, start, allowedNanos);
        if (wishRateUntil != null) keepWishRate(level, wishRateUntil, now, back);
        boolean onlyTimesMoved = q.size() == before;
        if (!onlyTimesMoved) save.setDirty();
        if (q.size() == 0) save.waits().clear();
        restored += back;
        return back;
    }

    private static Long wishRateStillOn(ServerLevel level, HealQueue q, long now) {
        Long until = AT_WISH_RATE_UNTIL.get(level.dimension());
        if (until == null || q.size() > 0 && now < until) return until;
        AT_WISH_RATE_UNTIL.remove(level.dimension());
        return null;
    }

    private static void keepWishRate(ServerLevel level, long until, long now, int back) {
        long keep = HealMath.wishKeeps(until, now, back);
        if (keep != until) AT_WISH_RATE_UNTIL.put(level.dimension(), keep);
    }

    private static int healDue(ServerLevel level, HealSave save, long now, int perTick, long start, long allowedNanos) {
        HealQueue q = save.queue();
        int back = 0, looked = 0, most = perTick * DUE_CHECKED_PER_BLOCK;
        while (back < perTick && looked < most) {
            boolean firstIsAlwaysTried = looked == 0;
            if (!firstIsAlwaysTried && HealMath.late(System.nanoTime() - start, usualBlockNanos, allowedNanos)) break;
            HealQueue.Entry e = q.next(now);
            if (e == null) break;
            back += healBottomUp(level, save, e, now, start, allowedNanos);
            looked++;
        }
        return back;
    }

    private static int healBottomUp(ServerLevel level, HealSave save, HealQueue.Entry e, long now, long start, long allowedNanos) {
        HealQueue q = save.queue();
        List<HealQueue.Entry> column = takeDueBlocksUnder(q, e, now);
        int back = 0;
        for (int i = column.size() - 1; i >= -1; i--) {
            boolean bottomIsAlwaysTried = i == column.size() - 1;
            if (!bottomIsAlwaysTried && HealMath.late(System.nanoTime() - start, usualBlockNanos, allowedNanos)) {
                postponeRest(q, column, i, e, now);
                break;
            }
            HealQueue.Entry above = i > 0 ? column.get(i - 1) : i == 0 ? e : null;
            back += healOne(level, save, i >= 0 ? column.get(i) : e, above, now);
        }
        column.clear();
        return back;
    }

    private static List<HealQueue.Entry> takeDueBlocksUnder(HealQueue q, HealQueue.Entry e, long now) {
        List<HealQueue.Entry> column = COLUMN;
        column.clear();
        long below = BlockPos.offset(e.pos(), 0, -1, 0);
        while (column.size() < MAX_BLOCKS_BELOW_FIRST && q.dueOf(below) <= now) {
            column.add(q.take(below));
            below = BlockPos.offset(below, 0, -1, 0);
        }
        return column;
    }

    private static void postponeRest(HealQueue q, List<HealQueue.Entry> column, int from, HealQueue.Entry top, long now) {
        for (int j = from; j >= 0; j--) q.postpone(column.get(j), now);
        q.postpone(top, now);
    }

    private static void giveUp(ServerLevel level) {
        dropped++;
        GIVEN_UP.merge(level.dimension(), 1, Integer::sum);
    }

    private static int healOne(ServerLevel level, HealSave save, HealQueue.Entry e, HealQueue.Entry above, long now) {
        HealQueue q = save.queue();
        BlockPos pos = BlockPos.of(e.pos());
        if (!level.isLoaded(pos)) {
            q.postpone(e, now + UNLOADED_RETRY_TICKS);
            return 0;
        }
        BlockState current = level.getBlockState(pos);
        if (!HealMath.restore(Block.getId(current), e.left(), e.original(), looseFluidFlowedIn(current))) {
            if (Block.getId(current) != e.original()) giveUp(level);
            save.waits().done(e.pos());
            return 0;
        }
        BlockState original = Block.stateById(e.original());
        if (!AttachedBlocks.hangsUnder(level, q, pos, original) && q.waitBelow(e, pos.below().asLong(), now, MIN_WAIT_BELOW)) {
            belowWaits++;
            return 0;
        }
        if (AttachedBlocks.mayNeedSupport(level, pos, original) && !AttachedBlocks.sandComesNext(q, pos, above, now)
                && !standsHereOrWaits(level, save, e, pos, original, now)) {
            return 0;
        }
        if (someoneInTheWay(level, pos, original)) {
            q.postpone(e, now + BLOCKED_RETRY_TICKS);
            return 0;
        }
        return putBack(level, save, e, pos, original);
    }

    private static boolean looseFluidFlowedIn(BlockState current) {
        return current.getBlock() instanceof LiquidBlock && !current.getFluidState().isSource();
    }

    private static boolean standsHereOrWaits(ServerLevel level, HealSave save, HealQueue.Entry e, BlockPos pos, BlockState original, long now) {
        if (!level.isAreaLoaded(pos, 1)) {
            save.queue().postpone(e, now + UNLOADED_RETRY_TICKS);
            return false;
        }
        if (original.canSurvive(level, pos)) return true;
        if (!AttachedBlocks.waitForSupport(level, save, e, original, now)) dropUnsupported(level, save, e, pos, original);
        return false;
    }

    private static void dropUnsupported(ServerLevel level, HealSave save, HealQueue.Entry e, BlockPos pos, BlockState original) {
        dropped++;
        save.waits().done(e.pos());
        Block.dropResources(original, level, pos);
    }

    private static boolean someoneInTheWay(ServerLevel level, BlockPos pos, BlockState original) {
        return !original.getCollisionShape(level, pos).isEmpty() && !level.getEntitiesOfClass(LivingEntity.class, new AABB(pos)).isEmpty();
    }

    private static int putBack(ServerLevel level, HealSave save, HealQueue.Entry e, BlockPos pos, BlockState original) {
        long t = System.nanoTime();
        if (!level.setBlock(pos, original, Block.UPDATE_ALL)) return 0;
        AttachedBlocks.settle(level, pos, original);
        save.waits().done(e.pos());
        usualBlockNanos = HealMath.blockAverage(usualBlockNanos, System.nanoTime() - t);
        if (level.random.nextInt(POOF_ONE_IN) == 0) {
            level.sendParticles(ParticleTypes.POOF, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, 1, 0.2, 0.05, 0.2, 0.01);
        }
        return 1;
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        AttachedBlocks.end();
        AT_WISH_RATE_UNTIL.clear();
        REFUSED_WHILE_FULL.clear();
        LET_GO.clear();
        GIVEN_UP.clear();
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        register(event.getDispatcher());
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(ZeroCommand.root()
                .then(ZeroCommand.HEAL.node()
                        .executes(ctx -> status(ctx.getSource()))
                        .then(opOnly("now")
                                .executes(ctx -> now(ctx.getSource())))
                        .then(opOnly("forget")
                                .executes(ctx -> forget(ctx.getSource())))
                        .then(opOnly("who")
                                .executes(ctx -> who(ctx.getSource(), HealBlame.DEFAULT_RADIUS))
                                .then(Commands.argument("radius", IntegerArgumentType.integer(1, HealBlame.MAX_RADIUS))
                                        .executes(ctx -> who(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "radius")))))
                        .then(opOnly("show")
                                .executes(ctx -> show(ctx.getSource(), HealBlame.DEFAULT_RADIUS))
                                .then(Commands.argument("radius", IntegerArgumentType.integer(1, HealBlame.MAX_RADIUS))
                                        .executes(ctx -> show(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "radius")))))
                        .then(opOnly("player")
                                .then(Commands.argument("player", GameProfileArgument.gameProfile())
                                        .executes(ctx -> player(ctx.getSource(), GameProfileArgument.getGameProfiles(ctx, "player")))))
                        .then(opOnly("wish")
                                .executes(ctx -> wished(ctx.getSource())))));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> opOnly(String literal) {
        return Commands.literal(literal).requires(ZeroCommand.HEAL_OPS::allowed);
    }

    private static int player(CommandSourceStack src, Collection<GameProfile> players) {
        if (!healingOn(src)) return 0;
        int total = 0;
        for (GameProfile profile : players) {
            int n = 0;
            for (ServerLevel level : src.getServer().getAllLevels()) n += hurryAtWishSpeed(level, profile.getId());
            total += n;
            int blocks = n;
            String name = profile.getName();
            if (blocks == 0) {
                src.sendSuccess(() -> Component.translatableWithFallback("dmzzero.heal.player.none",
                        "Nothing %s broke is waiting to heal, in any dimension.", name), false);
            } else {
                src.sendSuccess(() -> Component.translatableWithFallback("dmzzero.heal.player.now",
                        "%s blocks %s broke start coming back now at the wish's speed, in every dimension.", blocks, name)
                        .withStyle(ChatFormatting.GREEN), true);
            }
        }
        return total;
    }

    private static int hurryAtWishSpeed(ServerLevel level, UUID by) {
        HealSave save = HealSave.get(level);
        return savedAtWishSpeed(level, save, save.queue().hurry(level.getGameTime(), by));
    }

    public static int hurryWithin(ServerLevel level, LongPredicate where) {
        if (!ZeroConfig.SERVER.healing.get()) return 0;
        HealSave save = HealSave.get(level);
        return savedAtWishSpeed(level, save, save.queue().hurryWithin(level.getGameTime(), where));
    }

    private static int savedAtWishSpeed(ServerLevel level, HealSave save, int hurried) {
        if (hurried == 0) return 0;
        save.setDirty();
        atWishSpeed(level, hurried);
        return hurried;
    }

    private static void atWishSpeed(ServerLevel level, int blocks) {
        long ends = HealMath.wishEnds(level.getGameTime(), blocks, HealMath.perTick(ZeroConfig.SERVER.healWishPerSecond.get()));
        AT_WISH_RATE_UNTIL.merge(level.dimension(), ends, Math::max);
    }

    private static boolean healingOn(CommandSourceStack src) {
        if (ZeroConfig.SERVER.healing.get()) return true;
        src.sendFailure(Component.translatableWithFallback("dmzzero.heal.off", "The world doesn't heal itself on this server."));
        return false;
    }

    private static int who(CommandSourceStack src, int radius) {
        if (!healingOn(src)) return 0;
        HealQueue.Tally tally = HealSave.get(src.getLevel()).queue().tally(withinCube(BlockPos.containing(src.getPosition()), radius));
        for (Component line : HealBlame.lines(src.getServer(), tally, radius)) src.sendSuccess(() -> line, false);
        return tally.total();
    }

    private static int show(CommandSourceStack src, int radius) throws CommandSyntaxException {
        if (!healingOn(src)) return 0;
        ServerPlayer player = src.getPlayerOrException();
        if (!ZeroNetwork.reachable(player)) {
            src.sendFailure(Component.translatableWithFallback("dmzzero.heal.show.no_client", "Outlines need DMZ Zero in your game too."));
            return 0;
        }
        long[] spots = HealSave.get(src.getLevel()).queue().positions(withinCube(player.blockPosition(), radius), HealShowS2C.MAX);
        if (spots.length == 0) {
            src.sendSuccess(() -> Component.translatableWithFallback("dmzzero.heal.show.none",
                    "Nothing within %s blocks is waiting to heal.", radius), false);
            return 0;
        }
        ZeroNetwork.send(player, new HealShowS2C(spots, SHOW_SECONDS));
        int n = spots.length;
        src.sendSuccess(() -> Component.translatableWithFallback("dmzzero.heal.show.shown",
                "Outlining %s blocks waiting to heal within %s blocks, for %s seconds.", n, radius, SHOW_SECONDS), false);
        if (n == HealShowS2C.MAX) {
            src.sendSuccess(() -> Component.translatableWithFallback("dmzzero.heal.show.capped",
                    "That's only the first %s; a smaller radius shows the rest around you.", HealShowS2C.MAX).withStyle(ChatFormatting.GRAY), false);
        }
        return n;
    }

    private static LongPredicate withinCube(BlockPos at, int radius) {
        return p -> Math.abs(BlockPos.getX(p) - at.getX()) <= radius
                && Math.abs(BlockPos.getY(p) - at.getY()) <= radius && Math.abs(BlockPos.getZ(p) - at.getZ()) <= radius;
    }

    private static int status(CommandSourceStack src) {
        ServerLevel level = src.getLevel();
        if (!healingOn(src)) return 0;
        HealQueue q = HealSave.get(level).queue();
        if (q.size() == 0) {
            src.sendSuccess(() -> Component.translatableWithFallback("dmzzero.heal.none", "Nothing here is waiting to heal."), false);
        } else {
            long minutes = HealMath.minutesUntil(q.nextDue(), level.getGameTime());
            int n = q.size();
            src.sendSuccess(() -> Component.translatableWithFallback("dmzzero.heal.status", "%s damaged blocks here are waiting to heal. The next comes back in %s min.",
                    n, minutes), false);
        }
        int refused = refused(level);
        if (refused > 0) {
            int max = ZeroConfig.SERVER.healMaxBlocks.get();
            src.sendSuccess(() -> Component.translatableWithFallback("dmzzero.heal.full",
                    "%s damaged blocks here weren't remembered since the server started, because the list was full (maxBlocks %s). They won't heal.",
                    refused, max).withStyle(ChatFormatting.YELLOW), false);
        }
        int letGo = letGo(level);
        if (letGo > 0) {
            src.sendSuccess(() -> Component.translatableWithFallback("dmzzero.heal.let_go",
                    "%s damaged blocks far from everyone were let go since the server started, to make room for new damage. They won't heal.",
                    letGo).withStyle(ChatFormatting.YELLOW), false);
        }
        int givenUp = givenUp(level);
        if (givenUp > 0) {
            src.sendSuccess(() -> Component.translatableWithFallback("dmzzero.heal.given_up",
                    "%s damaged spots here were left as they are since the server started, because something else is there now.", givenUp), false);
        }
        return 1;
    }

    public static int givenUp(ServerLevel level) {
        return GIVEN_UP.getOrDefault(level.dimension(), 0);
    }

    private static int now(CommandSourceStack src) {
        if (!healingOn(src)) return 0;
        int n = hurryEverything(src.getLevel());
        src.sendSuccess(() -> Component.translatableWithFallback("dmzzero.heal.now", "%s damaged blocks here start coming back now.", n)
                .withStyle(ChatFormatting.GREEN), true);
        return n;
    }

    public static boolean waiting(ServerLevel level) {
        return HealSave.get(level).queue().size() > 0;
    }

    public static int wish(ServerLevel level) {
        int n = hurryEverything(level);
        if (n > 0) atWishSpeed(level, n);
        wishes++;
        return n;
    }

    private static int hurryEverything(ServerLevel level) {
        HealSave save = HealSave.get(level);
        int n = save.queue().hurry(level.getGameTime());
        save.setDirty();
        HangingSave.get(level).hurry(level.getGameTime());
        return n;
    }

    private static int wished(CommandSourceStack src) {
        if (!healingOn(src)) return 0;
        int n = wish(src.getLevel());
        Component line = n > 0
                ? Component.translatableWithFallback("dmzzero.heal.wish", "The land heals: %s damaged blocks here are coming back.", n).withStyle(ChatFormatting.GREEN)
                : Component.translatableWithFallback("dmzzero.heal.wish_none", "The land here has nothing left to heal.").withStyle(ChatFormatting.GRAY);
        for (ServerPlayer p : src.getLevel().players()) p.sendSystemMessage(line);
        if (src.getEntity() == null) src.sendSuccess(() -> line, false);
        return n;
    }

    public static boolean rushing(ServerLevel level) {
        return AT_WISH_RATE_UNTIL.containsKey(level.dimension());
    }

    public static int wishes() {
        return wishes;
    }

    private static int forget(CommandSourceStack src) {
        ServerLevel level = src.getLevel();
        HealSave save = HealSave.get(level);
        HealQueue q = save.queue();
        int n = q.size();
        q.clear();
        save.waits().clear();
        save.setDirty();
        HangingSave.get(level).giveBack(level.getGameTime());
        src.sendSuccess(() -> Component.translatableWithFallback("dmzzero.heal.forget", "Forgot %s damaged blocks here. They stay as they are.", n), true);
        return n;
    }

    public static int recordedCount() {
        return recorded;
    }

    public static int restoredCount() {
        return restored;
    }

    public static int droppedCount() {
        return dropped;
    }

    public static int belowWaitCount() {
        return belowWaits;
    }

    public static int fellCount() {
        return fell;
    }

    public static int landedCount() {
        return landed;
    }
}
