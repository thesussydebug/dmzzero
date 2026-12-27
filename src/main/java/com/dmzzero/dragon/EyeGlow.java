package com.dmzzero.dragon;

public final class EyeGlow {
    private static final float RISE = 4;
    private static final float SETTLED = 18;
    private static final float FLARE = 1.8f;

    private EyeGlow() {
    }

    public static float bright(float age, float fade) {
        return clamp(age / RISE) * (1 - clamp(fade));
    }

    public static float size(float age) {
        if (age <= RISE) return FLARE * clamp(age / RISE);
        float left = 1 - clamp((age - RISE) / (SETTLED - RISE));
        return 1 + (FLARE - 1) * left * left;
    }

    private static float clamp(float v) {
        return Math.max(0f, Math.min(1f, v));
    }
}
