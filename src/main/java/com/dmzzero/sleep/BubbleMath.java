package com.dmzzero.sleep;

public final class BubbleMath {
    public static final int PERIOD = 60;
    public static final float SMALLEST = 0.03f;
    public static final float LARGEST = 0.18f;
    private static final float SWELL = PERIOD * 0.65f;

    private BubbleMath() {
    }

    public static float radius(double ticks) {
        float t = (float) (((ticks % PERIOD) + PERIOD) % PERIOD);
        float full = t < SWELL ? t / SWELL : 1f - (t - SWELL) / (PERIOD - SWELL);
        return SMALLEST + (LARGEST - SMALLEST) * full * full * (3f - 2f * full);
    }

    public static double angle(int part, int parts) {
        return 2 * Math.PI * part / parts;
    }
}
