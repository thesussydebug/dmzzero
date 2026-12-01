package com.dmzzero.carts;

public final class CartMath {
    public static final double RAIL_LIMIT = 8.0;
    static final double SLOWEST = 5.0;
    private static final double HALFWAY_DAMAGE = 20;
    private static final int TICKS = 20;

    private CartMath() {
    }

    public static double blocksPerSecond(double meleeDamage, double fastest) {
        double slowest = Math.min(SLOWEST, fastest);
        if (!(meleeDamage > 0)) return slowest;
        if (Double.isInfinite(meleeDamage)) return fastest;
        return slowest + (fastest - slowest) * meleeDamage / (meleeDamage + HALFWAY_DAMAGE);
    }

    public static double perTick(double blocksPerSecond) {
        return blocksPerSecond / TICKS;
    }

    public static int ticks(double seconds) {
        return (int) Math.round(seconds * TICKS);
    }

    public static boolean firstIsAhead(double lookX, double lookZ, int firstX, int firstZ, int secondX, int secondZ) {
        return lookX * firstX + lookZ * firstZ >= lookX * secondX + lookZ * secondZ;
    }
}
