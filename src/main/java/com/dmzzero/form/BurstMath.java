package com.dmzzero.form;

import com.dmzzero.beam.BeamMath.V;
import com.dmzzero.swat.SwatMath;

public final class BurstMath {
    private static final double MIN_BLAST_SPEED = 1.2;

    private BurstMath() {
    }

    static int tier(int tier) {
        return Math.max(1, Math.min(5, tier));
    }

    public static double radius(double base, int tier) {
        return base + tier(tier);
    }

    public static double speed(double distance, double radius, int tier, double strength) {
        if (!Double.isFinite(distance) || !Double.isFinite(radius) || !Double.isFinite(strength)) return 0;
        if (radius <= 0 || strength <= 0 || distance >= radius) return 0;
        double falloff = 1 - Math.max(0, distance) / radius;
        return strength * (0.6 + 0.25 * tier(tier)) * falloff;
    }

    public static double lift(int tier) {
        return 0.2 + 0.05 * tier(tier);
    }

    public static double[] away(double dx, double dz) {
        double len = Math.hypot(dx, dz);
        if (!Double.isFinite(len) || len < 1e-6) return new double[]{1, 0};
        return new double[]{dx / len, dz / len};
    }

    public static double blastSpeed(double oldSpeed) {
        if (!Double.isFinite(oldSpeed)) return MIN_BLAST_SPEED;
        return Math.min(SwatMath.MAX_SPEED, Math.max(MIN_BLAST_SPEED, oldSpeed));
    }

    public static boolean ready(long now, long until) {
        return now >= until;
    }

    public static boolean reaches(V from, V dir, double length, V at, double radius) {
        double dl = dir.length();
        if (!(dl > 1e-9) || !(length > 0) || !(radius > 0) || !Double.isFinite(length) || !Double.isFinite(radius)) return false;
        V unit = dir.scale(1 / dl);
        double along = at.sub(from).dot(unit);
        if (!(along > 0)) return false;
        V near = from.add(unit.scale(Math.min(along, length)));
        return at.sub(near).length() <= radius;
    }
}
