package com.dmzzero.impact;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public final class LavaReactions {
    private static final int DEPTH = 6;
    private static final int TRIES = 16;
    private static final float SOUND_CHANCE = 0.15f;

    private LavaReactions() {
    }

    public static int spit(ServerLevel level, Vec3 center, double radius, int samples, float strength) {
        int hits = 0;
        for (int i = 0; i < samples; i++) {
            BlockPos surface = near(level, center, radius);
            if (surface == null) continue;
            hits++;
            embers(level, surface, 1 + (int) (2 * strength), strength);
        }
        if (hits > 0 && level.random.nextFloat() < SOUND_CHANCE) pop(level, center, 0.4f + 0.4f * strength);
        return hits;
    }

    public static int erupt(ServerLevel level, Vec3 center, int tier) {
        double reach = ImpactMath.shockwaveRadius(tier);
        int hits = 0;
        for (int i = 0; i < TRIES; i++) {
            BlockPos surface = near(level, center, reach);
            if (surface == null) continue;
            hits++;
            embers(level, surface, 3 + tier, 1f);
        }
        if (hits > 0) pop(level, center, 1f);
        return hits;
    }

    private static BlockPos near(ServerLevel level, Vec3 center, double radius) {
        double angle = level.random.nextDouble() * Math.PI * 2, away = Math.sqrt(level.random.nextDouble()) * radius;
        return ImpactWorld.surface(level, Mth.floor(center.x + Math.cos(angle) * away), Mth.floor(center.y) + 1,
                Mth.floor(center.z + Math.sin(angle) * away), DEPTH, FluidTags.LAVA);
    }

    private static void embers(ServerLevel level, BlockPos surface, int count, float strength) {
        double x = surface.getX() + 0.5, y = surface.getY() + 1.0, z = surface.getZ() + 0.5;
        level.sendParticles(ParticleTypes.LAVA, x, y, z, count, 0.3, 0.05, 0.3, 0.0);
        level.sendParticles(ParticleTypes.FLAME, x, y, z, 2 * count, 0.3, 0.1, 0.3, 0.02 + 0.06 * strength);
        if (strength > 0.6f) level.sendParticles(ParticleTypes.LARGE_SMOKE, x, y + 0.2, z, 1, 0.2, 0.1, 0.2, 0.02);
    }

    private static void pop(ServerLevel level, Vec3 at, float volume) {
        level.playSound(null, at.x, at.y, at.z, SoundEvents.LAVA_POP, SoundSource.BLOCKS, volume, 0.8f);
    }
}
