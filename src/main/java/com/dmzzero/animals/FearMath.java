package com.dmzzero.animals;

public final class FearMath {
    private FearMath() {
    }

    public static boolean fears(double animal, double fighter, double ratio) {
        if (!(animal > 0)) return true;
        if (!Double.isFinite(fighter) || !(fighter > 0)) return false;
        return Double.isFinite(animal) && fighter >= animal * Math.max(1.0, ratio);
    }

    public static boolean fresh(Long until, long now) {
        return until == null || now >= until;
    }

    public static double[] away(double fx, double fz, double ax, double az, double distance) {
        double dx = ax - fx, dz = az - fz, len = Math.sqrt(dx * dx + dz * dz);
        if (!(len > 1e-6) || !Double.isFinite(len)) return new double[]{ax, az - distance};
        return new double[]{ax + dx / len * distance, az + dz / len * distance};
    }
}
