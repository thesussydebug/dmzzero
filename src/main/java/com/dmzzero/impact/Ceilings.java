package com.dmzzero.impact;

import com.dmzzero.ZeroConfig;
import com.dmzzero.heal.WorldHealing;
import com.dragonminez.common.init.MainGameRules;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.PointedDripstoneBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class Ceilings {
    private static final int SPOTS = 24;
    private static final int CRUMBS = 8;
    private static final int PUFFS = 3;
    private static final BlockParticleOption PALE_DUST = new BlockParticleOption(ParticleTypes.FALLING_DUST, Blocks.CALCITE.defaultBlockState());

    private Ceilings() {
    }

    public static int dust(ServerLevel level, Vec3 at, int tier) {
        if (!shakes(tier)) return 0;
        double reach = reach(tier);
        int n = 0;
        for (int i = 0; i < SPOTS; i++) {
            double angle = level.random.nextDouble() * Math.PI * 2, far = Math.sqrt(level.random.nextDouble()) * reach;
            double x = at.x + Math.cos(angle) * far, z = at.z + Math.sin(angle) * far;
            BlockPos ceiling = above(level, Mth.floor(x), at.y, Mth.floor(z));
            if (ceiling == null) continue;
            BlockState state = level.getBlockState(ceiling);
            if (state.is(BlockTags.LEAVES)) continue;
            crumble(level, state, x, ceiling.getY(), z, tier);
            n++;
        }
        if (n > 0) level.playSound(null, at.x, at.y, at.z, SoundEvents.ROOTED_DIRT_BREAK, SoundSource.BLOCKS, 1f, 0.6f);
        return n;
    }

    private static void crumble(ServerLevel level, BlockState ceiling, double x, double y, double z, int tier) {
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ceiling), x, y - 0.1, z, CRUMBS, 0.4, 0.05, 0.4, 0.05);
        level.sendParticles(PALE_DUST, x, y - 0.1, z, CeilingMath.dust(tier), 0.5, 0.2, 0.5, 0.0);
        level.sendParticles(ParticleTypes.POOF, x, y - 0.3, z, PUFFS, 0.4, 0.1, 0.4, 0.01);
    }

    public static int loosen(ServerLevel level, ServerPlayer player, Vec3 at, int tier) {
        int most = ZeroConfig.SERVER.ceilingStalactites.get();
        if (most == 0 || !shakes(tier)) return 0;
        double reach = reach(tier);
        int fell = 0;
        for (BlockPos tip : tips(level, at, reach)) {
            if (fell >= most) break;
            double far = Math.hypot(tip.getX() + 0.5 - at.x, tip.getZ() + 0.5 - at.z);
            if (level.random.nextDouble() < CeilingMath.chance(far, reach) && drop(level, player, tip)) fell++;
        }
        return fell;
    }

    private static boolean shakes(int tier) {
        return ZeroConfig.SERVER.ceilings.get() && CeilingMath.shakes(tier, ZeroConfig.SERVER.ceilingTier.get());
    }

    private static double reach(int tier) {
        return LeafMath.reach(ImpactMath.shockwaveRadius(tier));
    }

    static BlockPos above(ServerLevel level, int x, double y, int z) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(x, Mth.floor(y) + 1, z);
        int from = pos.getY();
        if (!level.isLoaded(pos) || level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z) <= from) return null;
        int dy = CeilingMath.above(d -> open(level, pos.setY(from + d)));
        return dy < 0 ? null : new BlockPos(x, from + dy, z);
    }

    private static boolean open(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.getFluidState().isEmpty() && state.getCollisionShape(level, pos).isEmpty();
    }

    private static List<BlockPos> tips(ServerLevel level, Vec3 at, double reach) {
        List<BlockPos> found = new ArrayList<>();
        int r = Mth.ceil(reach), cx = Mth.floor(at.x), cz = Mth.floor(at.z);
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                if (dx * dx + dz * dz > reach * reach) continue;
                BlockPos ceiling = above(level, cx + dx, at.y, cz + dz);
                if (ceiling != null && stalactite(level.getBlockState(ceiling))) found.add(ceiling);
            }
        }
        found.sort(Comparator.comparingDouble(p -> p.distToCenterSqr(at.x, p.getY(), at.z)));
        return found;
    }

    private static boolean stalactite(BlockState state) {
        return state.getBlock() instanceof PointedDripstoneBlock && state.getValue(PointedDripstoneBlock.TIP_DIRECTION) == Direction.DOWN
                && state.getFluidState().isEmpty();
    }

    private static boolean drop(ServerLevel level, ServerPlayer player, BlockPos tip) {
        List<BlockPos> pieces = new ArrayList<>();
        for (BlockPos pos = tip; stalactite(level.getBlockState(pos)); pos = pos.above()) {
            if (pieces.size() == CeilingMath.LONGEST || !MainGameRules.canKiGrief(level, pos, player)) return false;
            pieces.add(0, pos);
        }
        for (BlockPos pos : pieces) WorldHealing.dropBlock(level, pos, level.getBlockState(pos), player);
        return true;
    }
}
