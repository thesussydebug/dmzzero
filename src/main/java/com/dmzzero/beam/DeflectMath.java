package com.dmzzero.beam;

import com.dmzzero.beam.BeamMath.V;

public final class DeflectMath {
    private static final float SKY_PITCH = -65f;
    private static final double BLOCKING_CONE_DEGREES = 60;
    private static final double WIDEST_CONE_DEGREES = 179;
    private static final double TOO_SHORT_TO_POINT = 1e-9;

    private DeflectMath() {
    }

    public static boolean strongerBy(double defenderPower, double casterPower, double ratio) {
        if (!Double.isFinite(defenderPower) || !Double.isFinite(casterPower) || defenderPower <= 0) return false;
        return defenderPower >= casterPower * ratio;
    }

    public static boolean weakHit(float damage, float maxHealth, double share) {
        if (!Float.isFinite(damage) || !Float.isFinite(maxHealth) || maxHealth <= 0) return false;
        return damage <= maxHealth * share;
    }

    public static boolean facing(V look, V beamDir) {
        return facing(look, beamDir, BLOCKING_CONE_DEGREES);
    }

    public static boolean facing(V look, V beamDir, double maxDegrees) {
        double ll = look.length(), bl = beamDir.length();
        if (!Double.isFinite(ll) || !Double.isFinite(bl) || ll < TOO_SHORT_TO_POINT || bl < TOO_SHORT_TO_POINT || !Double.isFinite(maxDegrees)) return false;
        double facingCos = -look.dot(beamDir) / (ll * bl);
        return facingCos >= Math.cos(Math.toRadians(Math.min(maxDegrees, WIDEST_CONE_DEGREES)));
    }

    public static float deflectedPitch(float pitch) {
        if (!Float.isFinite(pitch)) return SKY_PITCH;
        return Math.min(pitch, SKY_PITCH);
    }
}
