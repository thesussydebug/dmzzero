package com.dmzzero.sky;

import com.dmzzero.beam.BeamMath.V;

public final class CloudHoleMath {
    public static final int OPEN_TICKS = 15;
    public static final int HOLD_TICKS = 60;
    public static final int CLOSE_TICKS = 140;
    public static final double MIN_RADIUS = 10;
    public static final double MAX_RADIUS = 48;
    public static final double DRIFT_PER_TICK = 0.03;
    private static final double MIN_RISE_TO_CLOUDS = 0.25;

    private CloudHoleMath() {
    }

    public static V crossing(V origin, V dir, double length, double y) {
        if (!Double.isFinite(length) || !Double.isFinite(y) || !Double.isFinite(dir.y()) || Math.abs(dir.y()) < MIN_RISE_TO_CLOUDS) return null;
        double t = (y - origin.y()) / dir.y();
        if (!Double.isFinite(t) || t < 0 || t > length) return null;
        return new V(origin.x() + dir.x() * t, y, origin.z() + dir.z() * t);
    }

    public static double fullRadius(float beamSize) {
        if (!Float.isFinite(beamSize)) return MIN_RADIUS;
        return Math.max(MIN_RADIUS, Math.min(MAX_RADIUS, 9 + 6 * beamSize));
    }

    public static double radius(double full, int age, int endedAt) {
        if (endedAt < 0) return full * opened(age);
        double reached = full * opened(endedAt);
        int since = age - endedAt;
        if (since <= HOLD_TICKS) return reached;
        double c = Math.min(1, (since - HOLD_TICKS) / (double) CLOSE_TICKS);
        return reached * (1 - c * c);
    }

    public static boolean done(int age, int endedAt) {
        return endedAt >= 0 && age - endedAt >= HOLD_TICKS + CLOSE_TICKS;
    }

    public static double edge(double angle, int seed) {
        double p = seed * 2.399963;
        return 1 + 0.12 * Math.sin(3 * angle + p) + 0.07 * Math.sin(5 * angle + 1.7 * p) + 0.04 * Math.sin(9 * angle + 2.3 * p);
    }

    public static double driftX(int age, int endedAt) {
        if (endedAt < 0) return 0;
        return -DRIFT_PER_TICK * Math.max(0, age - endedAt);
    }

    private static double opened(int age) {
        if (age >= OPEN_TICKS) return 1;
        double t = (Math.max(0, age) + 1) / (double) (OPEN_TICKS + 1);
        return 1 - (1 - t) * (1 - t);
    }
}
