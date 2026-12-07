package com.dmzzero.beam;

public final class BeamWakeMath {
    private static final double SINE_OF_30_DEGREES = 0.5;
    public static final double START = 2.0;
    private static final float SMALLEST_SIZE = 0.5f;
    private static final float LARGEST_SIZE = 4f;
    private static final float BASE_REACH_BLOCKS = 3;
    private static final float REACH_BLOCKS_PER_SIZE = 2;
    private static final double LOWEST_HEIGHT_ABOVE_GROUND = -0.5;
    private static final double TOO_SHORT_TO_POINT = 1e-6;

    private BeamWakeMath() {
    }

    public static boolean skims(double dirY) {
        return Math.abs(dirY) <= SINE_OF_30_DEGREES;
    }

    public static double reach(float size) {
        float s = Float.isFinite(size) ? Math.max(SMALLEST_SIZE, Math.min(LARGEST_SIZE, size)) : SMALLEST_SIZE;
        return BASE_REACH_BLOCKS + REACH_BLOCKS_PER_SIZE * s;
    }

    public static float strength(double height, float size) {
        if (Double.isNaN(height) || height < LOWEST_HEIGHT_ABOVE_GROUND) return 0f;
        double s = 1 - Math.max(0, height) / reach(size);
        return (float) Math.max(0, Math.min(1, s));
    }

    public static int samples(double length, double spacing, int max) {
        if (!(length >= START) || !(spacing > 0)) return 0;
        return (int) Math.min(max, Math.floor((length - START) / spacing) + 1);
    }

    public static double sampleAt(int countedFromOne, double spacing) {
        return START + (countedFromOne - 1) * spacing;
    }

    public static double[] side(double dx, double dz) {
        double len = Math.sqrt(dx * dx + dz * dz);
        if (len < TOO_SHORT_TO_POINT) return new double[]{1, 0};
        return new double[]{-dz / len, dx / len};
    }
}
