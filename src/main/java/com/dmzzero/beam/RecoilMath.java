package com.dmzzero.beam;

import com.dmzzero.beam.BeamMath.V;

public final class RecoilMath {
    public static final double BASE = 0.9;
    public static final double MIN_SIZE_FACTOR = 0.5;
    public static final double MAX_SIZE_FACTOR = 2.5;
    public static final double GROUND_GRIP = 0.45;
    public static final double MAX_UP = 1.8;
    public static final double MAX_DOWN = 1.2;
    public static final double MAX_SIDE = 2.5;
    private static final double INSTANT_SHOT_KICK = 0.4;
    private static final double KICK_PER_FULL_CHARGE = 0.6;
    private static final double MOST_CHARGE_OVERCHARGED = 2;
    private static final double SHORTEST_DIRECTION = 0.5;

    private RecoilMath() {
    }

    public static double kick(String kiType) {
        if (kiType == null) return 0;
        return switch (kiType) {
            case "WAVE" -> 1.0;
            case "BEAM" -> 0.8;
            case "LASER" -> 0.35;
            default -> 0;
        };
    }

    public static double sizeFactor(float size, float defaultSize) {
        if (!(defaultSize > 0) || !Float.isFinite(size)) return 1.0;
        return Math.max(MIN_SIZE_FACTOR, Math.min(MAX_SIZE_FACTOR, size / (double) defaultSize));
    }

    public static double chargeFactor(float chargePercentOver100) {
        if (!Float.isFinite(chargePercentOver100)) return 1.0;
        double c = Math.max(0, Math.min(MOST_CHARGE_OVERCHARGED, chargePercentOver100));
        return INSTANT_SHOT_KICK + KICK_PER_FULL_CHARGE * c;
    }

    public static double strength(String kiType, float size, float defaultSize, float charge, double configStrength) {
        if (!(configStrength > 0)) return 0;
        return BASE * kick(kiType) * sizeFactor(size, defaultSize) * chargeFactor(charge) * configStrength;
    }

    public static V push(V look, double strength, boolean onGround) {
        if (!(strength > 0) || !finite(look)) return new V(0, 0, 0);
        V dir = look.normalize();
        if (dir.length() < SHORTEST_DIRECTION) return new V(0, 0, 0);
        double x = -dir.x() * strength, y = -dir.y() * strength, z = -dir.z() * strength;
        if (onGround) {
            y = Math.max(0, y);
            x *= GROUND_GRIP;
            z *= GROUND_GRIP;
        }
        y = Math.max(-MAX_DOWN, Math.min(MAX_UP, y));
        double side = Math.hypot(x, z);
        if (side > MAX_SIDE) {
            x *= MAX_SIDE / side;
            z *= MAX_SIDE / side;
        }
        return new V(x, y, z);
    }

    private static boolean finite(V v) {
        return Double.isFinite(v.x()) && Double.isFinite(v.y()) && Double.isFinite(v.z());
    }
}
