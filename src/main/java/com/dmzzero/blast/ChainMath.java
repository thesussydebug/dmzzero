package com.dmzzero.blast;

public final class ChainMath {
    private ChainMath() {
    }

    public static float share(double firstShare, int jumped, int jumps) {
        int hits = Math.max(0, jumps) + 1, left = Math.max(0, hits - Math.max(0, jumped));
        return (float) (firstShare * left / hits);
    }

    public static float shrink(float share) {
        return (float) Math.sqrt(Math.min(1f, Math.max(0f, share)));
    }

    public static float pace(double distance, int ticksLeft, float slowest, float fastest) {
        float needed = (float) TargetMath.speed(distance, ticksLeft);
        return Math.max(slowest, Math.min(needed, fastest));
    }
}
