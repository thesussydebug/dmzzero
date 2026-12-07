package com.dmzzero.charge;

public final class OverchargeMath {
    private OverchargeMath() {
    }

    public static double extraPercent(int level, double perLevel, double most) {
        if (level <= 0 || !(perLevel > 0) || !(most > 0)) return 0.0;
        return Math.min(level * perLevel, most);
    }

    public static float capacity(float max, double percent, boolean overcharging) {
        if (!overcharging || !(percent > 0) || !(max > 0)) return max;
        return (float) Math.min(max * (1.0 + percent / 100.0), Float.MAX_VALUE / 2);
    }

    public static float fillPerTick(float normal, double percent, int seconds) {
        return seconds <= 0 || !(percent > 0) ? 0f : (float) (normal * percent / 100.0 / (seconds * 20.0));
    }

    public static float topUp(float last, float current, float cap, float perTick, int ticks) {
        float gained = current - last;
        if (current >= cap || gained < 0f || perTick <= 0f) return current;
        float least = perTick * ticks;
        return gained >= least ? current : Math.min(cap, last + least);
    }

    public static float fadePerTick(float normal, double percent, int seconds) {
        return seconds <= 0 ? Float.MAX_VALUE : (float) (normal * percent / 100.0 / (seconds * 20.0));
    }

    public static float fade(float ceiling, float current, float normal, float step) {
        float next = Math.min(ceiling - step, Math.max(current, normal));
        return Math.max(normal, next);
    }

    public static float spendBonus(float current, float normal, double most) {
        if (!(normal > 0f) || !(current > normal) || !(most > 0)) return 0f;
        return (float) Math.min(most, (current - normal) / (double) normal);
    }

    public static String percentText(float shown, float max) {
        if (!(max > 0f) || !(shown > max)) return null;
        double tenths = Math.round(shown / (double) max * 1000.0);
        return tenths % 10.0 == 0.0 ? (long) (tenths / 10.0) + "%" : tenths / 10.0 + "%";
    }

    public static boolean heldAtFull(float value, float max, float serverMax) {
        if (!(max > 0f) || !(serverMax > 0f)) return false;
        return value >= max * 0.99f && Math.abs(max - serverMax) <= max * 0.01f;
    }

    public static boolean worthSending(float sent, float now, float normal) {
        return Math.abs(now - sent) >= Math.max(1e-3f, normal * 0.001f);
    }
}
