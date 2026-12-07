package com.dmzzero.magic;

import com.dmzzero.beam.BeamMath.V;

public final class TelekinesisMath {
    public static final double SLACK = 4;
    private static final V STILL = new V(0, 0, 0);

    private TelekinesisMath() {
    }

    public static boolean canLift(double caster, double target, double ratio) {
        if (!Double.isFinite(caster) || !Double.isFinite(target) || !Double.isFinite(ratio)) return false;
        return caster > 0 && target >= 0 && target <= caster * ratio;
    }

    public static V holdPoint(V eye, V look, double distance, double halfHeight) {
        return eye.add(look.normalize().scale(distance)).sub(new V(0, halfHeight, 0));
    }

    public static V pull(V at, V target, double gain, double max) {
        V d = target.sub(at).scale(gain);
        double len = d.length();
        if (!Double.isFinite(len)) return STILL;
        return len > max ? d.scale(max / len) : d;
    }

    public static V toss(V look, double speed) {
        V n = look.normalize();
        double len = n.length();
        if (!Double.isFinite(len) || len < 0.5 || !Double.isFinite(speed) || speed <= 0) return STILL;
        return n.scale(speed);
    }

    public static float impact(double melee, double share, double speed, double throwSpeed) {
        if (!Double.isFinite(melee) || !Double.isFinite(share) || !Double.isFinite(speed) || !Double.isFinite(throwSpeed)) return 0f;
        if (melee <= 0 || share <= 0 || speed <= 0 || throwSpeed <= 0) return 0f;
        return (float) (melee * share * Math.min(1.0, speed / throwSpeed));
    }

    public static boolean breaksFree(int chargedTicks, int needTicks) {
        return needTicks > 0 && chargedTicks >= needTicks;
    }

    public static boolean expired(long ageTicks, int maxSeconds) {
        return ageTicks >= maxSeconds * 20L;
    }

    public static boolean slipped(double distance, double range) {
        return !Double.isFinite(distance) || distance > range + SLACK;
    }
}
