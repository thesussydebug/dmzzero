package com.dmzzero.tail;

import java.util.Locale;

public final class TailMath {
    public static final double BEHIND_DEGREES = 60.0;
    public static final long DAY = 24000L;

    private TailMath() {
    }

    public static boolean behind(float bodyYaw, double dx, double dz) {
        double length = Math.sqrt(dx * dx + dz * dz);
        if (length < 1.0E-3) return false;
        double yaw = Math.toRadians(bodyYaw);
        double facing = (-Math.sin(yaw) * dx + Math.cos(yaw) * dz) / length;
        return facing <= -Math.cos(Math.toRadians(BEHIND_DEGREES));
    }

    public static long dueAt(long now, double days) {
        return now + Math.round(Math.max(0.0, days) * DAY);
    }

    public static String days(double days) {
        String text = String.format(Locale.ROOT, "%.1f", days);
        return text.endsWith(".0") ? text.substring(0, text.length() - 2) : text;
    }
}
