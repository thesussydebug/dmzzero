package com.dmzzero.form;

public final class KiMasteryMath {
    private static final double FULL = 1.0 - 1e-6;
    private static final double MAX_BONUS = 10.0;

    private KiMasteryMath() {
    }

    public static boolean mastered(boolean form, double formShare, boolean stack, double stackShare) {
        if (!form && !stack) return false;
        return (!form || formShare >= FULL) && (!stack || stackShare >= FULL);
    }

    public static double costFactor(boolean mastered, double setting) {
        if (!mastered || !Double.isFinite(setting)) return 1.0;
        return Math.max(0.0, Math.min(1.0, setting));
    }

    public static float damage(float amount, boolean mastered, double bonus) {
        if (!mastered || !Double.isFinite(bonus) || bonus <= 0 || !Float.isFinite(amount) || amount <= 0) return amount;
        return (float) (amount * (1.0 + Math.min(bonus, MAX_BONUS)));
    }
}
