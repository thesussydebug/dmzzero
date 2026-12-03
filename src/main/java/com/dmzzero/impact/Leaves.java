package com.dmzzero.impact;

import com.dmzzero.ZeroConfig;
import com.dmzzero.beam.BeamMath.V;
import com.dmzzero.heal.WorldHealing;
import com.dragonminez.common.init.MainGameRules;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

// shockwaves, sonic booms and smashes near trees tear leaves loose, and charging ki shakes a few loose. the particles are
// vanilla's, so everyone sees them; only a strong form's shockwave strips the leaf blocks, and those heal like any other ki damage
public final class Leaves {
    private static final int MAX_SPOTS = 24;
    private static final int PER_SPOT = 3;
    private static final int TEAR_SAMPLES = 1024;
    private static final int SHAKE_SPOTS = 6;
    private static final int SHAKE_SAMPLES = 128;
    private static final float SHAKE_STRENGTH = 0.3f;
    private static final int MAX_STRIPPED = 64;
    private static int shaken;

    private Leaves() {
    }

    public static int tear(ServerLevel level, Vec3 at, double radius, float strength) {
        if (!ZeroConfig.SERVER.leaves.get()) return 0;
        List<BlockPos> spots = sample(level, at, radius, TEAR_SAMPLES);
        nearestFirst(spots, at);
        int n = Math.min(MAX_SPOTS, spots.size());
        for (int i = 0; i < n; i++) release(level, spots.get(i), at, radius, strength, PER_SPOT);
        if (n > 0) level.playSound(null, at.x, at.y, at.z, SoundEvents.AZALEA_LEAVES_BREAK, SoundSource.BLOCKS, 0.6f + 0.4f * strength, 0.9f);
        return n;
    }

    public static int shake(ServerLevel level, Vec3 at, double radius, float strength) {
        if (!ZeroConfig.SERVER.leaves.get() || !ZeroConfig.SERVER.chargeLeaves.get()) return 0;
        List<BlockPos> spots = sample(level, at, radius, SHAKE_SAMPLES);
        if (spots.isEmpty()) return 0;
        int n = Math.min(SHAKE_SPOTS, spots.size());
        for (int i = 0; i < n; i++) release(level, spots.get(i), at, radius, SHAKE_STRENGTH * strength, 1);
        if (level.random.nextInt(3) == 0) level.playSound(null, at.x, at.y, at.z, SoundEvents.AZALEA_LEAVES_STEP, SoundSource.BLOCKS, 0.35f, 1.0f);
        shaken++;
        return n;
    }

    public static int shaken() {
        return shaken;
    }

    private static void release(ServerLevel level, BlockPos pos, Vec3 at, double radius, float strength, int count) {
        BlockParticleOption leaf = new BlockParticleOption(ParticleTypes.BLOCK, level.getBlockState(pos));
        V vel = LeafMath.velocity(new V(pos.getX() + 0.5 - at.x, pos.getY() + 0.5 - at.y, pos.getZ() + 0.5 - at.z), radius, strength);
        for (int k = 0; k < count; k++) {
            level.sendParticles(leaf, pos.getX() + level.random.nextDouble(), pos.getY() + level.random.nextDouble(),
                    pos.getZ() + level.random.nextDouble(), 0, vel.x(), vel.y(), vel.z(), 1.0);
        }
    }

    public static int strip(ServerLevel level, ServerPlayer player, Vec3 at, double radius, int tier) {
        if (!ZeroConfig.SERVER.leafStrip.get() || !LeafMath.strips(tier, ZeroConfig.SERVER.leafStripTier.get())) return 0;
        int n = 0;
        for (BlockPos pos : find(level, at, radius)) {
            if (n >= MAX_STRIPPED) break;
            BlockState state = level.getBlockState(pos);
            if (!MainGameRules.canKiGrief(level, pos, player)) continue;
            if (WorldHealing.breakBlock(level, pos, state, false, player)) n++;
        }
        return n;
    }

    // closest first; never looks into unloaded chunks
    static List<BlockPos> find(ServerLevel level, Vec3 at, double radius) {
        int r = LeafMath.reach(radius);
        List<BlockPos> found = new ArrayList<>();
        if (r == 0) return found;
        BlockPos center = BlockPos.containing(at);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int r2 = r * r;
        for (int dx = -r; dx <= r; dx++) {
            for (int dy = -r; dy <= r; dy++) {
                for (int dz = -r; dz <= r; dz++) {
                    if (dx * dx + dy * dy + dz * dz > r2) continue;
                    pos.set(center.getX() + dx, center.getY() + dy, center.getZ() + dz);
                    if (isLeaf(level, pos)) found.add(pos.immutable());
                }
            }
        }
        nearestFirst(found, at);
        return found;
    }

    static List<BlockPos> sample(ServerLevel level, Vec3 at, double radius, int budget) {
        int r = LeafMath.reach(radius);
        int samples = LeafMath.samples(r, budget);
        Set<BlockPos> found = new LinkedHashSet<>();
        BlockPos center = BlockPos.containing(at);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        RandomSource random = level.random;
        int side = 2 * r + 1, r2 = r * r;
        for (int i = 0; i < samples; i++) {
            int dx = random.nextInt(side) - r, dy = random.nextInt(side) - r, dz = random.nextInt(side) - r;
            if (dx * dx + dy * dy + dz * dz > r2) continue;
            pos.set(center.getX() + dx, center.getY() + dy, center.getZ() + dz);
            if (isLeaf(level, pos)) found.add(pos.immutable());
        }
        return new ArrayList<>(found);
    }

    private static boolean isLeaf(ServerLevel level, BlockPos pos) {
        return level.isLoaded(pos) && level.getBlockState(pos).is(BlockTags.LEAVES);
    }

    private static void nearestFirst(List<BlockPos> spots, Vec3 at) {
        spots.sort(Comparator.comparingDouble(p -> p.distToCenterSqr(at)));
    }
}
