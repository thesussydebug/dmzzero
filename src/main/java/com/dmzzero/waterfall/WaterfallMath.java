package com.dmzzero.waterfall;

public final class WaterfallMath {
    public static final double STILL_DRIFT_PER_SECOND = 1.0;

    private WaterfallMath() {
    }

    public static boolean still(double dx, double dz, double most) {
        return dx * dx + dz * dz <= most * most;
    }

    public static int next(int seconds, boolean under, boolean still) {
        return under && still ? seconds + 1 : 0;
    }

    public static boolean due(int seconds, int every) {
        return every > 0 && seconds > 0 && seconds % every == 0;
    }
}
