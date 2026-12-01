package com.dmzzero.sleep;

public final class RestMath {
    public static final int DAY = 24000;
    public static final int VANILLA_AWAKE = 3 * DAY;

    private RestMath() {
    }

    public static boolean rested(int ticksAwake, int level, double nightsPerLevel) {
        if (level <= 0 || !(nightsPerLevel > 0)) return false;
        return ticksAwake < VANILLA_AWAKE + level * nightsPerLevel * DAY;
    }
}
