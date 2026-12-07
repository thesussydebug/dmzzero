package com.dmzzero.blast;

import net.minecraft.SharedConstants;

public final class ChargeMath {
    private ChargeMath() {
    }

    public static float share(long heldTicks, int maxTicks) {
        if (maxTicks <= 0 || heldTicks <= 0) return 0f;
        return (float) Math.min(1.0, heldTicks / (double) maxTicks);
    }

    public static float grown(float base, float share, double atFull) {
        return (float) (base * (1 + (atFull - 1) * Math.max(0, Math.min(1, share))));
    }

    public static float kiPerTick(float maxKi, double shareOfMaxPerSecond) {
        return (float) (Math.max(0, maxKi) * Math.max(0, shareOfMaxPerSecond) / SharedConstants.TICKS_PER_SECOND);
    }

    public static double[] spreadAngles(int balls, double degreesApart) {
        double[] out = new double[Math.max(0, balls)];
        for (int i = 0; i < out.length; i++) out[i] = (i - (out.length - 1) / 2.0) * degreesApart;
        return out;
    }
}
