package com.dmzzero.flight;

import net.minecraft.util.Mth;

public final class FlightMath {
    public static final double TELEPORT_PER_TICK = 8.0;
    public static final int BOOM_COOLDOWN = 60;
    static final double REARM = 0.8;
    private static final int SPAN = 3;
    private static final double TOO_SHORT_TO_POINT = 1e-9;
    private static final double SLOWEST_WAKE = 0.25;
    private static final double FULL_WAKE_FACTOR = 1.5;
    private static final double STEEP_RING = 0.9;

    private FlightMath() {
    }

    public static final class Track {
        private final double[] xs;
        private final double[] ys;
        private final double[] zs;
        private int count;
        private int head = -1;

        public Track() {
            this(SPAN);
        }

        public Track(int averagedOverTicks) {
            xs = new double[averagedOverTicks + 1];
            ys = new double[averagedOverTicks + 1];
            zs = new double[averagedOverTicks + 1];
        }

        public void add(double x, double y, double z) {
            if (count > 0) {
                double dx = x - xs[head], dy = y - ys[head], dz = z - zs[head];
                if (dx * dx + dy * dy + dz * dz > TELEPORT_PER_TICK * TELEPORT_PER_TICK) count = 0;
            }
            head = (head + 1) % xs.length;
            xs[head] = x;
            ys[head] = y;
            zs[head] = z;
            count = Math.min(count + 1, xs.length);
        }

        public void reset() {
            count = 0;
        }

        private int oldest() {
            return Math.floorMod(head - (count - 1), xs.length);
        }

        public double speed() {
            if (count < 2) return 0.0;
            int o = oldest();
            double dx = xs[head] - xs[o], dy = ys[head] - ys[o], dz = zs[head] - zs[o];
            return Math.sqrt(dx * dx + dy * dy + dz * dz) / (count - 1);
        }

        public double[] direction() {
            if (count < 2) return new double[]{0, 0, 0};
            int o = oldest();
            double dx = xs[head] - xs[o], dy = ys[head] - ys[o], dz = zs[head] - zs[o];
            double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (len < TOO_SHORT_TO_POINT) return new double[]{0, 0, 0};
            return new double[]{dx / len, dy / len, dz / len};
        }
    }

    public static final class Boom {
        private boolean armed = true;
        private long readyAt;

        public boolean update(double speed, double boomSpeed, long now) {
            if (speed < boomSpeed * REARM) armed = true;
            if (!armed || speed < boomSpeed || now < readyAt) return false;
            armed = false;
            readyAt = now + BOOM_COOLDOWN;
            return true;
        }
    }

    public static float wake(double speed, double height, double wakeSpeed, double maxHeight) {
        if (speed < wakeSpeed || height > maxHeight || height < 0) return 0f;
        double fast = Mth.clamp((speed - wakeSpeed) / (wakeSpeed * FULL_WAKE_FACTOR) + SLOWEST_WAKE, 0.0, 1.0);
        double low = 1.0 - height / (maxHeight + 1.0);
        return (float) Mth.clamp(fast * low, 0.0, 1.0);
    }

    public static double[][] ringAround(double[] dir) {
        double ax = dir[0], ay = dir[1], az = dir[2];
        double ux, uy, uz;
        if (Math.abs(ay) < STEEP_RING) {
            ux = -az;
            uy = 0;
            uz = ax;
        } else {
            ux = 1;
            uy = 0;
            uz = 0;
        }
        double ul = Math.sqrt(ux * ux + uy * uy + uz * uz);
        ux /= ul;
        uy /= ul;
        uz /= ul;
        double vx = ay * uz - az * uy, vy = az * ux - ax * uz, vz = ax * uy - ay * ux;
        return new double[][]{{ux, uy, uz}, {vx, vy, vz}};
    }
}
