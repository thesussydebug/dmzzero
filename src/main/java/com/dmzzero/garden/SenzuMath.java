package com.dmzzero.garden;

public final class SenzuMath {
    public static final long DAY = 24_000;
    private static final long HOUR = 1_000;
    public static final int RIPE = 3;

    private SenzuMath() {
    }

    public static long ripenTicks(double days) {
        if (!Double.isFinite(days) || days <= 0) return DAY;
        return Math.max(20, Math.round(days * DAY));
    }

    public static long ripenTicks(double days, double speed) {
        long normal = ripenTicks(days);
        if (!Double.isFinite(speed) || speed <= 1) return normal;
        return Math.max(20, Math.round(normal / speed));
    }

    public static int age(long now, long since, long ripen, boolean picked) {
        if (ripe(now, since, ripen)) return RIPE;
        long elapsed = Math.max(0, now - since);
        int stage = (int) Math.min(2, elapsed * 3 / Math.max(1, ripen));
        return Math.max(picked ? 1 : 0, stage);
    }

    public static boolean ripe(long now, long since, long ripen) {
        return now >= since && now - since >= ripen;
    }

    public static int signal(int age) {
        return Math.max(0, Math.min(age, RIPE)) * 5;
    }

    public static String days(long ticks) {
        return plain(ticks / (double) DAY);
    }

    public static String plain(double value) {
        double tenths = Math.round(value * 10) / 10.0;
        return tenths == Math.floor(tenths) ? String.valueOf((long) tenths) : String.format(java.util.Locale.ROOT, "%.1f", tenths);
    }

    public static boolean justRipened(long now, long since, long ripen, long every) {
        long past = now - since - ripen;
        return past >= 0 && past < every;
    }

    public static long hoursLeft(long now, long since, long ripen) {
        return ripe(now, since, ripen) ? 0 : hours(ripen - Math.max(0, now - since));
    }

    public static long hours(long ticks) {
        return ticks <= 0 ? 0 : Math.max(1, (ticks + HOUR - 1) / HOUR);
    }

    public static boolean becameReady(long readyAt, long left, long now) {
        return readyAt > left && readyAt <= now;
    }
}
