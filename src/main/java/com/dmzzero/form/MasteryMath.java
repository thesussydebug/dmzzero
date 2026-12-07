package com.dmzzero.form;

public final class MasteryMath {
    private static final double DEFAULT_MAX = 100.0;

    private MasteryMath() {
    }

    public static double amount(Double maxMastery, double percent) {
        double max = maxMastery == null ? DEFAULT_MAX : maxMastery;
        if (!Double.isFinite(max) || !Double.isFinite(percent) || max <= 0 || percent <= 0) return 0;
        return max * percent / 100.0;
    }

    public static boolean ready(long nowMs, long lastPaidMs, int cooldownMinutes) {
        if (lastPaidMs <= 0 || cooldownMinutes <= 0) return true;
        return nowMs - lastPaidMs >= cooldownMinutes * 60_000L;
    }
}
