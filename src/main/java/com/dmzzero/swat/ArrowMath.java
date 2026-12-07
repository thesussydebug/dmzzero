package com.dmzzero.swat;

public final class ArrowMath {

    private ArrowMath() {
    }

    public static boolean bounces(double targetPower, double shooterPower, boolean shooterRated, double ratio, double minPower) {
        if (!Double.isFinite(targetPower) || targetPower < minPower) return false;
        if (!shooterRated) return true;
        if (!Double.isFinite(shooterPower) || shooterPower < 0) return false;
        return targetPower >= shooterPower * ratio;
    }

    public static double hit(double damage, double speed) {
        if (!Double.isFinite(damage) || !Double.isFinite(speed) || damage < 0 || speed < 0) return 0;
        return damage * speed;
    }
}
