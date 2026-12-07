package com.dmzzero.flight;

import net.minecraft.util.Mth;

public final class RunMath {
    public static final int SPAN = 8;
    private static final double STRENGTH_AT_DUST_SPEED = 0.25;

    private RunMath() {
    }

    public static float strength(double speed, double runSpeed) {
        if (!(runSpeed > 0) || !(speed >= runSpeed)) return 0f;
        return (float) Mth.clamp(STRENGTH_AT_DUST_SPEED + (1 - STRENGTH_AT_DUST_SPEED) * (speed - runSpeed) / runSpeed, 0.0, 1.0);
    }

    public static int bits(float strength) {
        return strength <= 0f ? 0 : 1 + Math.round(4 * strength);
    }
}
