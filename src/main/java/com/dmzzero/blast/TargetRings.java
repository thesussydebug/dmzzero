package com.dmzzero.blast;

import com.dragonminez.common.init.MainParticles;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

import java.util.List;

final class TargetRings {
    private static final int EVERY = 12;
    private static final int POINTS = 24;
    private static final float DOT_SIZE = 1.25f;
    private static final double HEIGHT = 0.15;
    private static final double RADIUS = 1.0;
    private static final double SAME_SPOT = 0.3;
    private static final double WAVE_SIZE = 0.8;
    private static final double SEEN_FROM = 96;

    private TargetRings() {
    }

    static void keep(ServerLevel level, List<Vec3> spots, int rgb, long now) {
        if (now % EVERY != 0) return;
        for (int i = 0; i < spots.size(); i++) {
            if (!drawnBefore(spots, i)) ring(level, spots.get(i), rgb, now / EVERY);
        }
    }

    static void place(ServerLevel level, Vec3 spot, int rgb) {
        send(level, spot, MainParticles.KI_SPLASH_WAVE.get(), spot.x, spot.y + 0.1, spot.z, rgb, WAVE_SIZE, 0);
        ring(level, spot, rgb, 0);
    }

    private static boolean drawnBefore(List<Vec3> spots, int index) {
        Vec3 spot = spots.get(index);
        for (int i = 0; i < index; i++) {
            if (spots.get(i).distanceToSqr(spot) < SAME_SPOT * SAME_SPOT) return true;
        }
        return false;
    }

    private static void ring(ServerLevel level, Vec3 spot, int rgb, long turn) {
        ParticleOptions dot = new DustParticleOptions(Vec3.fromRGB24(rgb).toVector3f(), DOT_SIZE);
        Vec3 glow = Vec3.fromRGB24(BlastColor.deep(rgb));
        for (int i = 0; i < POINTS; i++) {
            double[] at = TargetMath.ringPoint(i, POINTS, RADIUS);
            double x = spot.x + at[0], y = spot.y + HEIGHT, z = spot.z + at[1];
            if ((i + turn) % 2 == 0) send(level, spot, MainParticles.DIVINE.get(), x, y, z, glow.x, glow.y, glow.z);
            else send(level, spot, dot, x, y, z, 0, 0, 0);
        }
    }

    private static void send(ServerLevel level, Vec3 spot, ParticleOptions particle, double x, double y, double z, double dx, double dy, double dz) {
        for (ServerPlayer viewer : level.players()) {
            if (viewer.distanceToSqr(spot) < SEEN_FROM * SEEN_FROM) level.sendParticles(viewer, particle, true, x, y, z, 0, dx, dy, dz, 1);
        }
    }
}
