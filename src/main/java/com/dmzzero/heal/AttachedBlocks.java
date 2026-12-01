package com.dmzzero.heal;

import com.dmzzero.ZeroConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.BasePressurePlateBlock;
import net.minecraft.world.level.block.BaseRailBlock;
import net.minecraft.world.level.block.BigDripleafStemBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.DiodeBlock;
import net.minecraft.world.level.block.DirtPathBlock;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.RedStoneWireBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.UUID;
import java.util.function.Supplier;

public final class AttachedBlocks {
    private static final int SUPPORT_RETRY = 40;
    private static ServerLevel breakingIn;
    private static long breaking;
    private static BlockState before;
    private static boolean kiBlast;
    private static UUID by;

    private AttachedBlocks() {
    }

    public static void begin(Level level, BlockPos pos, BlockState state, boolean ki, UUID player) {
        if (!(level instanceof ServerLevel server)) return;
        breakingIn = server;
        breaking = pos.asLong();
        before = state;
        kiBlast = ki;
        by = player;
    }

    public static void end() {
        breakingIn = null;
        before = null;
        by = null;
    }

    public static <T> T during(ServerLevel level, BlockPos pos, BlockState state, boolean ki, UUID player, Supplier<T> change) {
        begin(level, pos, state, ki, player);
        try {
            return change.get();
        } finally {
            end();
        }
    }

    public static void end(Level level) {
        if (level instanceof ServerLevel) end();
    }

    public static boolean keep(LevelAccessor level, BlockPos pos, BlockState state) {
        if (!keeps(level, pos, state)) return false;
        WorldHealing.record(breakingIn, pos, state, state.getFluidState().createLegacyBlock(), kiBlast, by);
        return true;
    }

    private static boolean keeps(LevelAccessor level, BlockPos pos, BlockState state) {
        if (breakingIn == null || level != breakingIn || pos.asLong() == breaking) return false;
        if (!WorldHealing.heals(breakingIn, before, kiBlast) || !WorldHealing.heals(breakingIn, state, kiBlast)) return false;
        HealQueue q = HealSave.get(breakingIn).queue();
        boolean lower = DoubleBlocks.lowerHalf(state);
        if (DoubleBlocks.half(state) && !lower && !q.pending(pos.below().asLong())) return false;
        return !q.pending(pos.asLong()) && HealMath.roomWith(q.pending(breaking), lower ? 2 : 1, q.size(), ZeroConfig.SERVER.healMaxBlocks.get());
    }

    public static void popFromAbove(ServerLevel level, BlockPos pos, int flags) {
        if ((flags & Block.UPDATE_NEIGHBORS) != 0) return;
        BlockPos above = pos.above();
        BlockState state = level.getBlockState(above);
        Block block = state.getBlock();
        boolean waitsForNeighbours = block instanceof BaseRailBlock || block instanceof RedStoneWireBlock || block instanceof DiodeBlock;
        if (waitsForNeighbours && keeps(level, above, state)) level.neighborChanged(above, before.getBlock(), pos);
    }

    static boolean mayNeedSupport(ServerLevel level, BlockPos pos, BlockState original) {
        Block block = original.getBlock();
        return !original.isCollisionShapeFullBlock(level, pos) && !(block instanceof FarmBlock) && !(block instanceof DirtPathBlock)
                && !(block instanceof BigDripleafStemBlock);
    }

    static boolean hangsUnder(ServerLevel level, HealQueue q, BlockPos pos, BlockState original) {
        BlockPos below = pos.below();
        int under = q.originalOf(below.asLong());
        if (under < 0 || falls(original) || !level.isAreaLoaded(pos, 1)) return false;
        BlockState hanging = Block.stateById(under);
        return mayNeedSupport(level, below, hanging) && !DoubleBlocks.half(hanging) && !hanging.canSurvive(level, below)
                && original.canSurvive(level, pos);
    }

    private static boolean falls(BlockState state) {
        return state.getBlock() instanceof FallingBlock;
    }

    static boolean sandComesNext(HealQueue q, BlockPos pos, HealQueue.Entry above, long now) {
        if (above != null) return falls(Block.stateById(above.original()));
        long next = pos.above().asLong();
        return q.dueOf(next) <= now && falls(Block.stateById(q.originalOf(next)));
    }

    static boolean waitForSupport(ServerLevel level, HealSave save, HealQueue.Entry e, BlockState original, long now) {
        if (DoubleBlocks.half(original)) return false;
        HealQueue q = save.queue();
        BlockPos pos = BlockPos.of(e.pos());
        long due = Long.MAX_VALUE;
        boolean supportComes = false;
        for (Direction d : Direction.values()) {
            BlockPos next = pos.relative(d);
            int there = q.originalOf(next.asLong());
            if (there < 0) continue;
            due = Math.min(due, q.dueOf(next.asLong()));
            BlockState support = Block.stateById(there);
            supportComes |= !mayNeedSupport(level, next, support) && !falls(support);
        }
        if (!supportComes && !save.waits().again(e.pos())) return false;
        q.postpone(e, due == Long.MAX_VALUE ? now + SUPPORT_RETRY : Math.max(now + SUPPORT_RETRY, due));
        return true;
    }

    static void settle(ServerLevel level, BlockPos pos, BlockState state) {
        Block block = state.getBlock();
        if (block instanceof ButtonBlock || block instanceof BasePressurePlateBlock) level.scheduleTick(pos, block, 1);
    }
}
