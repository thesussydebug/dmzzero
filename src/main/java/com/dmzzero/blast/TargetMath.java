package com.dmzzero.blast;

import net.minecraft.SharedConstants;

public final class TargetMath {
    private TargetMath() {
    }

    public static int ticks(double seconds) {
        return Math.max(1, (int) Math.round(seconds * SharedConstants.TICKS_PER_SECOND));
    }

    public static float kiFor(int index, float maxKi, double shareOfMax) {
        if (index <= 0) return 0f;
        return (float) (Math.max(0, maxKi) * Math.max(0, shareOfMax));
    }

    public static boolean due(long firingSince, long now, int shot, int gapTicks) {
        return now - firingSince >= (long) shot * Math.max(1, gapTicks);
    }

    public static double speed(double distance, int ticks) {
        return Math.max(0, distance) / Math.max(1, ticks);
    }

    public static double[] ringPoint(int index, int points, double radius) {
        double angle = 2 * Math.PI * index / Math.max(1, points);
        return new double[]{Math.cos(angle) * radius, Math.sin(angle) * radius};
    }
}
