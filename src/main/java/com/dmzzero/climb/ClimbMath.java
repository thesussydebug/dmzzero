package com.dmzzero.climb;

public final class ClimbMath {
    private static final double GRAVITY = 0.08;

    private ClimbMath() {
    }

    public static double factor(double speed, double maxBoost) {
        if (!Double.isFinite(speed) || !Double.isFinite(maxBoost) || maxBoost < 0) return 1;
        return Math.max(1, Math.min(speed, 1 + maxBoost));
    }

    public static double up(double push, double factor) {
        return GRAVITY + (push - GRAVITY) * factor;
    }

    public static double down(double slide, double factor) {
        return slide * factor;
    }
}
