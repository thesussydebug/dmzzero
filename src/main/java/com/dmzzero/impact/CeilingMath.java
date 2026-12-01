package com.dmzzero.impact;

import java.util.function.IntPredicate;

public final class CeilingMath {
    static final int HEIGHT = 16;
    static final int STEP = 3;
    static final int LONGEST = 16;
    private static final double NEAR_CHANCE = 0.75;
    private static final double FAR_CHANCE = 0.25;

    private CeilingMath() {
    }

    public static int above(IntPredicate open) {
        boolean air = false;
        for (int dy = 0; dy <= HEIGHT; dy++) {
            if (open.test(dy)) air = true;
            else if (air) return dy;
            else if (dy >= STEP) return -1;
        }
        return -1;
    }

    public static boolean shakes(int tier, int weakest) {
        return tier >= weakest;
    }

    public static double chance(double distance, double reach) {
        if (!(reach > 0)) return 0;
        double share = Math.max(0, Math.min(1, distance / reach));
        return NEAR_CHANCE + (FAR_CHANCE - NEAR_CHANCE) * share;
    }

    public static int dust(int tier) {
        return 4 + 2 * Math.max(0, tier);
    }
}
