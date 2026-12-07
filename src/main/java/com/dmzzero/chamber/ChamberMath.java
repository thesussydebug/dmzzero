package com.dmzzero.chamber;

public final class ChamberMath {
    public static final int HOUSE = 0;
    public static final int OUT = 1;
    public static final int DEEP = 2;
    public static final int FAR = 3;
    public static final int SILENT = 0;
    public static final int HEAVY = 1;
    public static final int HEAVIER = 2;
    public static final double COMFORT = 20;
    public static final double HOT_SWING = 30;
    public static final double COLD_SWING = 60;
    public static final double HOT_AT = 35;
    public static final double HOT_MAX = 50;
    public static final double COLDEST = -40;
    public static final int FULL_FREEZE = 140;
    public static final int FROST_CAP = 130;
    public static final int MAX_AIR = 300;
    public static final int WINDED_UNTIL = 90;
    private static final double[] SWING = {0, 0.35, 0.7, 1.0};
    private static final double SLOWEST_STAMINA = 0.4;
    private static final float MOST_EXHAUSTION = 0.4f;
    private static final double AURA_SHARE_OF_SWING = 0.5;
    private static final int VANILLA_THAW_PER_TICK = 2;
    private static final int NET_FROST_PER_TICK = 1;
    private static final int THICK_AIR_REFILL = 4;
    private static final int DEEP_RESTING_REFILL = 2;
    private static final int FAR_RESTING_REFILL = 1;

    private ChamberMath() {
    }

    public record Box(double minX, double minZ, double maxX, double maxZ) {
        public double distance(double x, double z) {
            double dx = Math.max(0, Math.max(minX - x, x - maxX));
            double dz = Math.max(0, Math.max(minZ - z, z - maxZ));
            return Math.sqrt(dx * dx + dz * dz);
        }
    }

    public static int zone(double distance, int outAt, int deepAt, int farAt) {
        if (distance >= farAt) return FAR;
        if (distance >= deepAt) return DEEP;
        if (distance >= outAt) return OUT;
        return HOUSE;
    }

    public static double temperature(long time, int cycleTicks, int zone, boolean aura) {
        double s = Math.sin(2 * Math.PI * Math.floorMod(time, cycleTicks) / cycleTicks);
        double swing = SWING[clampZone(zone)] * (aura ? AURA_SHARE_OF_SWING : 1.0);
        return COMFORT + swing * (s >= 0 ? HOT_SWING * s : COLD_SWING * s);
    }

    public static double staminaFactor(double temp) {
        if (temp <= HOT_AT) return 1.0;
        return Math.max(SLOWEST_STAMINA, 1.0 - (1.0 - SLOWEST_STAMINA) * (temp - HOT_AT) / (HOT_MAX - HOT_AT));
    }

    public static float exhaustion(double temp) {
        if (temp <= HOT_AT) return 0f;
        return (float) Math.min(MOST_EXHAUSTION, MOST_EXHAUSTION * (temp - HOT_AT) / (HOT_MAX - HOT_AT));
    }

    public static int frostTarget(double temp) {
        if (temp >= 0) return 0;
        return (int) Math.min(FROST_CAP, Math.round(FROST_CAP * -temp / -COLDEST));
    }

    public static int frostStep(int frozen, int target) {
        return frozen < target ? Math.min(target, frozen + VANILLA_THAW_PER_TICK + NET_FROST_PER_TICK) : frozen;
    }

    public static boolean thinAir(int zone) {
        return zone >= DEEP;
    }

    public static int airStep(int air, int zone, boolean exerting, boolean breathless, long tick) {
        if (breathless || !thinAir(zone)) return Math.min(MAX_AIR, air + THICK_AIR_REFILL);
        if (exerting) {
            int drain = zone >= FAR ? 1 : (tick % 2 == 0 ? 1 : 0);
            return Math.max(0, air - drain);
        }
        return Math.min(MAX_AIR, air + (zone >= FAR ? FAR_RESTING_REFILL : DEEP_RESTING_REFILL));
    }

    public static boolean winded(boolean wasWinded, int air) {
        return wasWinded ? air < WINDED_UNTIL : air <= 0;
    }

    public static boolean breathless(String race) {
        return "frostdemon".equals(race) || "majin".equals(race);
    }

    public static double tp(int zone, double out, double deep, double far) {
        return switch (clampZone(zone)) {
            case OUT -> out;
            case DEEP -> deep;
            case FAR -> far;
            default -> 1.0;
        };
    }

    public static int descentLine(int from, int to) {
        if (to <= HOUSE || to <= from) return SILENT;
        return from <= HOUSE ? HEAVY : HEAVIER;
    }

    public static double htcOnTop(double withoutHtc, double htc) {
        return Math.max(0, withoutHtc) * Math.max(0, htc);
    }

    public static double passiveMastery(double amount, boolean inChamber, double multiplier) {
        if (!inChamber || !Double.isFinite(multiplier) || multiplier <= 1 || !(amount > 0)) return amount;
        return amount * multiplier;
    }

    private static int clampZone(int zone) {
        return Math.max(HOUSE, Math.min(FAR, zone));
    }
}
