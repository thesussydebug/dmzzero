package com.dmzzero.transmission;

import java.util.Comparator;
import java.util.List;

public final class ShoulderMath {
    public static final double MIN_GAP = 0.7;

    private ShoulderMath() {
    }

    public record Near(int id, double distance, boolean crouching, boolean sameParty, boolean ok) {
    }

    public record Spot(double x, double z) {
    }

    public static List<Integer> pick(List<Near> near, double reach, int most) {
        return near.stream()
                .filter(n -> n.crouching() && n.sameParty() && n.ok() && Double.isFinite(n.distance()) && n.distance() <= reach)
                .sorted(Comparator.comparingDouble(Near::distance))
                .limit(Math.max(0, most))
                .map(Near::id)
                .toList();
    }

    public static boolean holdsOn(boolean shift, boolean flying, boolean gliding) {
        return shift && !flying && !gliding;
    }

    public static boolean keptInOtherworld(boolean otherworldOn, boolean alive, int returnTimer, boolean creativeOrSpectator, boolean toOtherworld) {
        return otherworldOn && !alive && returnTimer <= 0 && !creativeOrSpectator && !toOtherworld;
    }

    public static String reason(boolean inArena, boolean keptDead, boolean chamberShut) {
        if (inArena) return "arena";
        if (keptDead) return "otherworld";
        if (chamberShut) return "chamber";
        return "ok";
    }

    public static int affordable(int wanted, double ki, double costEach) {
        if (wanted <= 0 || !Double.isFinite(costEach)) return 0;
        if (costEach <= 0) return wanted;
        if (!Double.isFinite(ki) || ki <= 0) return 0;
        return (int) Math.min(wanted, Math.floor(ki / costEach));
    }

    public static Spot beside(double dx, double dy, double dz, double reach) {
        double x = Double.isFinite(dx) ? dx : 0, z = Double.isFinite(dz) ? dz : 0;
        double len = Math.hypot(x, z);
        double want = Math.max(MIN_GAP, Math.min(len, Math.max(MIN_GAP, reach)));
        if (len < 1e-6) return new Spot(want, 0);
        return new Spot(x / len * want, z / len * want);
    }
}
