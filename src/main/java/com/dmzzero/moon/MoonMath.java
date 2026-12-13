package com.dmzzero.moon;

import com.dmzzero.beam.BeamMath.V;

public final class MoonMath {
    public static final double AIM_DEGREES = 8;
    static final double MIN_ELEVATION_DEGREES = 5;
    public static final int NEW_MOON = 4;
    public static final int BLAST_TICKS = 20;
    public static final float BLAST_SWELL = 1.8f;
    private static final long DAY = 24000L;
    private static final double MINUTE = 1200.0;

    private MoonMath() {
    }

    public static V direction(float timeOfDay) {
        double a = timeOfDay * Math.PI * 2;
        return new V(Math.sin(a), -Math.cos(a), 0);
    }

    public static boolean hit(V aim, float timeOfDay) {
        return near(aim, timeOfDay, AIM_DEGREES);
    }

    public static boolean hit(V aim, MoonSpot spot) {
        return near(aim, spot, AIM_DEGREES);
    }

    public static boolean near(V dir, float timeOfDay, double degrees) {
        return within(dir, direction(timeOfDay), degrees);
    }

    public static boolean near(V dir, MoonSpot spot, double degrees) {
        return degrees > 0 && within(dir, spot.direction(), Math.max(degrees, Math.toDegrees(spot.radius())));
    }

    private static boolean within(V dir, V moon, double degrees) {
        if (!(degrees > 0)) return false;
        double length = dir.length(), far = moon.length();
        if (!usable(length) || !usable(far)) return false;
        if (moon.y() / far < Math.sin(Math.toRadians(MIN_ELEVATION_DEGREES))) return false;
        return dir.dot(moon) / (length * far) >= Math.cos(Math.toRadians(Math.min(degrees, 180)));
    }

    private static boolean usable(double length) {
        return length > 1e-9 && !Double.isInfinite(length);
    }

    public static boolean shows(int phase) {
        return Math.floorMod(phase, 8) != NEW_MOON;
    }

    public static boolean destroyable(boolean on, boolean plus, boolean withPlus) {
        return on && (!plus || withPlus);
    }

    public static boolean oozaru(String form) {
        return "oozaru".equalsIgnoreCase(form) || "goldenoozaru".equalsIgnoreCase(form);
    }

    public static boolean destroys(String kiType) {
        if (kiType == null) return false;
        return switch (kiType) {
            case "WAVE", "BEAM", "LASER", "GIANT_BALL", "MEDIUM_BALL" -> true;
            default -> false;
        };
    }

    public static long returnsAt(long now, int days) {
        return now + days * DAY;
    }

    public static boolean returnsByItself(long now, long returnsAt, boolean onlyByWish) {
        return !onlyByWish && now >= returnsAt;
    }

    public static long minutesLeft(long now, long returnsAt) {
        return Math.max(0, (long) Math.ceil((returnsAt - now) / MINUTE));
    }

    public static boolean night(float timeOfDay, float rain, float thunder) {
        double wet = 1.0 - rain * 5.0f / 16.0;
        double storm = 1.0 - thunder * 5.0f / 16.0;
        double sun = 0.5 + 2.0 * Math.max(-0.25, Math.min(0.25, Math.cos(timeOfDay * Math.PI * 2)));
        int darkness = (int) ((1.0 - sun * wet * storm) * 11.0);
        return darkness >= 4;
    }

    public static float size(float vanilla, boolean gone, int blastAge, float partial) {
        if (!gone) return vanilla;
        if (blastAge < 0 || blastAge >= BLAST_TICKS) return 0f;
        float t = Math.min(1f, (blastAge + partial) / BLAST_TICKS);
        float eased = 1f - (1f - t) * (1f - t);
        return vanilla * (1f + (BLAST_SWELL - 1f) * eased);
    }
}
