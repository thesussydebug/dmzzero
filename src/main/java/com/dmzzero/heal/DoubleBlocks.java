package com.dmzzero.heal;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.EnumProperty;

import java.util.UUID;

// a door or a tall plant is two blocks. breaking one makes vanilla pop the other off with its drops, where healing doesn't
// see it, and only half of it came back. so the other half is taken out first, without drops, and remembered too
public final class DoubleBlocks {
    private static final EnumProperty<DoubleBlockHalf> HALF = BlockStateProperties.DOUBLE_BLOCK_HALF;
    // no neighbour updates: they'd pop the half that's about to break
    private static final int QUIET = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    private DoubleBlocks() {
    }

    /** The other half of a block about to break, already out. */
    public record Taken(BlockPos at, BlockState was) {
        /** For a block that didn't break after all. */
        public void putBack(ServerLevel level) {
            level.setBlock(at, was, QUIET);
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

    /** Takes out the other half of the block about to break at pos, when that block will heal. Null if nothing was taken. */
    public static Taken takeOther(ServerLevel level, BlockPos pos, BlockState state, boolean kiBlast, UUID by) {
        if (!half(state) || !WorldHealing.willRecord(level, pos, state, kiBlast)) return null;
        BlockPos at = state.getValue(HALF) == DoubleBlockHalf.LOWER ? pos.above() : pos.below();
        BlockState other = level.getBlockState(at);
        if (!other.is(state.getBlock()) || other.getValue(HALF) == state.getValue(HALF)) return null;
        if (!WorldHealing.willRecord(level, at, other, kiBlast)) return null;
        BlockState left = other.getFluidState().createLegacyBlock();
        if (!level.setBlock(at, left, QUIET)) return null;
        WorldHealing.record(level, at, other, left, kiBlast, by);
        return new Taken(at, other);
    }
}
