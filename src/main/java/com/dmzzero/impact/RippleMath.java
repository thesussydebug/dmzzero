package com.dmzzero.impact;

// rings spreading over water from under a charging fighter
public final class RippleMath {
    /** Ticks between one fighter's rings, and how long each lasts. */
    public static final int PERIOD = 12;
    public static final int LIFE = 40;
    public static final int SEGMENTS = 48;
    /** Blocks above the water where charging no longer reaches it. */
    public static final double MAX_HEIGHT = 6;
    /** Drawn this far above the surface, so it doesn't flicker with it. */
    public static final double LIFT = 0.015;
    public static final int HOVER_PERIOD = 20;
    public static final double HOVER_SPEED = 0.2;
    public static final double HOVER_HEIGHT = 4;
    private static final float HOVER_STRENGTH = 0.6f;
    private static final float START = 0.5f;
    private static final float REACH = 8f;
    private static final float ALPHA = 0.55f;

    private RippleMath() {
    }

    /** 1 at the surface, fading to 0 at MAX_HEIGHT above it. Feet under the surface count as at it. */
    public static float strength(double height) {
        if (!Double.isFinite(height)) return 0f;
        return (float) Math.max(0, Math.min(1, 1 - height / MAX_HEIGHT));
    }

    public static boolean hovering(boolean flying, double horizontalSpeed) {
        return flying && Double.isFinite(horizontalSpeed) && horizontalSpeed <= HOVER_SPEED;
    }

    public static int waitLeft(int waiting, int period) {
        int left = Math.max(0, waiting - 1);
        return period > 0 ? Math.min(left, period - 1) : left;
    }

    public static float hoverStrength(double height) {
        if (!Double.isFinite(height) || height > HOVER_HEIGHT) return 0f;
        return HOVER_STRENGTH * strength(height);
    }

    /** Fast at first, slowing as it spreads. */
    public static float radius(float age) {
        float t = progress(age);
        return START + (REACH - START) * (1 - (1 - t) * (1 - t));
    }

    public static float width(float age) {
        return 0.25f + 0.55f * progress(age);
    }

    public static float alpha(float age) {
        float t = progress(age);
        return ALPHA * (1 - t) * Math.min(1f, t * 8);
    }

    public static double angle(double segment) {
        return Math.PI * 2 * segment / SEGMENTS;
    }

    /** Water's own pale foam with some of the aura's color in it. */
    public static int tint(int aura) {
        return mix(aura >> 16 & 0xFF) << 16 | mix(aura >> 8 & 0xFF) << 8 | mix(aura & 0xFF);
    }

    private static int mix(int channel) {
        return Math.round(channel * 0.35f + 255 * 0.65f);
    }

    private static float progress(float age) {
        return Math.max(0f, Math.min(1f, age / LIFE));
    }
}
