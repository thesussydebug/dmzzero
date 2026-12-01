package com.dmzzero.flight;

public final class MiningMath {
    public static final double VANILLA_SHARE = 0.2;
    private static final float PENALTY = 5f;

    private MiningMath() {
    }

    public static float inFlight(float airborneSpeed, double share) {
        return airborneSpeed * (PENALTY * (float) share);
    }

    public static float underwater(float slowedSpeed, boolean slowedByWater, boolean slowedAfloat, double share) {
        float full = slowedSpeed * (slowedByWater ? PENALTY : 1f) * (slowedAfloat ? PENALTY : 1f);
        return Math.max(slowedSpeed, full * (float) share);
    }
}
