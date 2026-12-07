package com.dmzzero.heal;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.EnumProperty;

import java.util.UUID;

public final class DoubleBlocks {
    private static final EnumProperty<DoubleBlockHalf> HALF = BlockStateProperties.DOUBLE_BLOCK_HALF;
    private static final int QUIET_UPDATE = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    private DoubleBlocks() {
    }

    public record Taken(BlockPos at, BlockState was) {
        public void putBack(ServerLevel level) {
            level.setBlock(at, was, QUIET_UPDATE);
            HealSave save = HealSave.get(level);
            if (save.queue().forget(at.asLong(), Block.getId(was))) save.setDirty();
        }
    }

    public static boolean half(BlockState state) {
        return state.hasProperty(HALF);
    }

    static boolean lowerHalf(BlockState state) {
        return half(state) && state.getValue(HALF) == DoubleBlockHalf.LOWER;
    }

    public static Taken takeOther(ServerLevel level, BlockPos pos, BlockState state, boolean kiBlast, UUID by) {
        if (!half(state) || !WorldHealing.willRecord(level, pos, state, kiBlast)) return null;
        BlockPos at = state.getValue(HALF) == DoubleBlockHalf.LOWER ? pos.above() : pos.below();
        BlockState other = level.getBlockState(at);
        if (!other.is(state.getBlock()) || other.getValue(HALF) == state.getValue(HALF)) return null;
        if (!WorldHealing.willRecord(level, at, other, kiBlast)) return null;
        BlockState left = other.getFluidState().createLegacyBlock();
        if (!level.setBlock(at, left, QUIET_UPDATE)) return null;
        WorldHealing.record(level, at, other, left, kiBlast, by);
        return new Taken(at, other);
    }
}
