package com.dmzzero.station;

public final class BurnMath {
    private static final int IDLE_EVERY = 4;

    private BurnMath() {
    }

    public static int energy(int burnTicks) {
        return burnTicks <= 0 ? 0 : burnTicks - (burnTicks + IDLE_EVERY - 1) / IDLE_EVERY;
    }
}
