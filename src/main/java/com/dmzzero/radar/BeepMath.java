package com.dmzzero.radar;

public final class BeepMath {
    public static final int SILENT = -1;
    public static final int FASTEST = 4;
    public static final int SLOWEST = 40;
    public static final double FOUND = 4.0;

    private BeepMath() {
    }

    public static int ticksBetween(double distance, int range) {
        if (range <= 0 || !(distance <= range)) return SILENT;
        return (int) Math.round(FASTEST + (SLOWEST - FASTEST) * (distance / range));
    }

    public static boolean found(double dx, double dy, double dz) {
        return dx * dx + dy * dy + dz * dz <= FOUND * FOUND;
    }
}
