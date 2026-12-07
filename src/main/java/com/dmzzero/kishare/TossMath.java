package com.dmzzero.kishare;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class TossMath {
    public static final double SPEED = 1.2;
    public static final double CATCH = 1.2;
    public static final int LIFE = 60;
    private static final double STEER = 0.35;
    private static final double ARRIVED = 1e-9;
    public static final float FULL_CHARGE = 100f;
    private static final float OVERCHARGE_SPAN = 75f;

    private TossMath() {
    }

    public static float amount(float maxKi, float currentKi, double share) {
        if (currentKi <= 0) return 0f;
        return (float) Math.min(currentKi, maxKi * share);
    }

    public static boolean caught(double distance, double radius) {
        return distance <= radius;
    }

    public static float chargeAfter(float percent, float ki, double fullPrice, float limit) {
        if (!(ki > 0f) || !(fullPrice > 0) || !(percent < limit)) return percent;
        return Math.min(limit, percentAt(costShare(percent) + ki / fullPrice));
    }

    public static float price(float from, float to, double fullPrice) {
        return (float) Math.max(0.0, (costShare(to) - costShare(from)) * fullPrice);
    }

    static double costShare(float percent) {
        if (percent <= FULL_CHARGE) return Math.max(0f, percent) / FULL_CHARGE;
        return 1.0 + (percent - FULL_CHARGE) / OVERCHARGE_SPAN;
    }

    static float percentAt(double share) {
        if (share <= 1.0) return (float) (Math.max(0.0, share) * FULL_CHARGE);
        return (float) (FULL_CHARGE + (share - 1.0) * OVERCHARGE_SPAN);
    }

    public static final class Orb {
        public double x, y, z;
        public double vx, vy, vz;

        public Orb(double x, double y, double z, double vx, double vy, double vz) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.vx = vx;
            this.vy = vy;
            this.vz = vz;
        }

        public void step(double tx, double ty, double tz, double speed) {
            double dx = tx - x, dy = ty - y, dz = tz - z;
            double d = Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (d < ARRIVED) return;
            double want = Math.min(speed, d) / d;
            vx += (dx * want - vx) * STEER;
            vy += (dy * want - vy) * STEER;
            vz += (dz * want - vz) * STEER;
            double v = Math.sqrt(vx * vx + vy * vy + vz * vz);
            double neverPastTheTarget = Math.min(speed, d);
            if (v > neverPastTheTarget) {
                vx *= neverPastTheTarget / v;
                vy *= neverPastTheTarget / v;
                vz *= neverPastTheTarget / v;
            }
            x += vx;
            y += vy;
            z += vz;
        }

        public double distanceTo(double tx, double ty, double tz) {
            double dx = tx - x, dy = ty - y, dz = tz - z;
            return Math.sqrt(dx * dx + dy * dy + dz * dz);
        }
    }

    public static final class Cooldowns {
        private final Map<UUID, Long> until = new HashMap<>();

        public void start(UUID id, long now, long ticks) {
            until.values().removeIf(end -> end <= now);
            until.put(id, now + ticks);
        }

        public int size() {
            return until.size();
        }

        public long remaining(UUID id, long now) {
            Long end = until.get(id);
            return end == null ? 0 : Math.max(0, end - now);
        }

        public void clear() {
            until.clear();
        }
    }
}
