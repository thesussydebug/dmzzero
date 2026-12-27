package com.dmzzero.flight;

import java.util.Arrays;

public final class TouchdownMath {
    public static final int TAKEOFF_WINDOW = 8;
    public static final int LANDING_COOLDOWN = 10;
    private static final double RISING = 0.15;
    private static final int FALL_SPAN = 3;
    private static final long LONG_AGO = Long.MIN_VALUE / 2;
    private static final double STRENGTH_AT_THRESHOLD = 0.25;
    private static final double FASTEST_FALL = 3.92;
    private static final double DRAG = 0.98;
    private static final double HEAVY_DROP = 2.0;
    private static final double HEAVY_REACH = 0.5;
    private static final double HEAVY_PITCH = 0.2;

    public enum Event { NONE, TAKEOFF, LANDING }

    private TouchdownMath() {
    }

    public static final class Feet {
        private boolean known;
        private double lastX, lastY, lastZ;
        private boolean ground;
        private boolean launched;
        private long leftAt;
        private long landedAt = LONG_AGO;
        private final double[] recentDrops = new double[FALL_SPAN];
        private int fallAt;
        private double blocksPerTick;
        private double groundX, groundY, groundZ;
        private double highest;
        private boolean flew;

        public Event step(double x, double y, double z, boolean onGround, boolean flying, long now, double takeoffSpeed, double landingSpeed,
                          double extraFall) {
            if (!Double.isFinite(x) || !Double.isFinite(y) || !Double.isFinite(z)) return Event.NONE;
            if (!known) {
                known = true;
                startOver(x, y, z, onGround, now);
                return Event.NONE;
            }
            double dx = x - lastX, dy = y - lastY, dz = z - lastZ;
            double moved = Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (moved > FlightMath.TELEPORT_PER_TICK) {
                Arrays.fill(recentDrops, 0);
                startOver(x, y, z, onGround, now);
                return Event.NONE;
            }
            if (onGround) return touchGround(x, y, z, dy, now, landingSpeed, extraFall);
            if (ground) {
                ground = false;
                leftAt = now - 1;
            }
            Event event = Event.NONE;
            if (flying && !launched && now - leftAt <= TAKEOFF_WINDOW && dy > RISING && moved >= takeoffSpeed) {
                event = Event.TAKEOFF;
                blocksPerTick = moved;
                launched = true;
            }
            flew |= flying;
            fallAt = (fallAt + 1) % recentDrops.length;
            recentDrops[fallAt] = Math.max(0, -dy);
            move(x, y, z, false, now);
            return event;
        }

        private void startOver(double x, double y, double z, boolean onGround, long now) {
            ground = onGround;
            launched = !onGround;
            highest = y;
            flew = false;
            move(x, y, z, onGround, now);
        }

        private Event touchGround(double x, double y, double z, double dy, long now, double landingSpeed, double extraFall) {
            Event event = Event.NONE;
            double deepestDrop = Math.max(fall(), -dy);
            boolean real = flew || highest - y >= fallFor(landingSpeed, extraFall) || deepestDrop >= 2 * landingSpeed;
            if (!ground && real && deepestDrop >= landingSpeed && now - landedAt >= LANDING_COOLDOWN) {
                event = Event.LANDING;
                blocksPerTick = deepestDrop;
                landedAt = now;
            }
            ground = true;
            launched = false;
            flew = false;
            Arrays.fill(recentDrops, 0);
            move(x, y, z, true, now);
            return event;
        }

        private double fall() {
            double most = 0;
            for (double f : recentDrops) most = Math.max(most, f);
            return most;
        }

        private void move(double x, double y, double z, boolean onGround, long now) {
            lastX = x;
            lastY = y;
            lastZ = z;
            highest = onGround ? y : Math.max(highest, y);
            if (onGround) {
                groundX = x;
                groundY = y;
                groundZ = z;
                leftAt = now;
            }
        }

        public boolean touchesDown(boolean onGround) {
            return known && !ground && onGround;
        }

        public boolean dropped(double y, boolean onGround) {
            return touchesDown(onGround) && highest - y >= HEAVY_DROP;
        }

        public double speed() {
            return blocksPerTick;
        }

        public double groundX() {
            return groundX;
        }

        public double groundY() {
            return groundY;
        }

        public double groundZ() {
            return groundZ;
        }
    }

    public static boolean tracks(boolean spectator, boolean passenger, boolean inWater, boolean vanillaFlying, boolean flySkill) {
        boolean vanillaFlightWithoutDmzs = vanillaFlying && !flySkill;
        return !spectator && !passenger && !inWater && !vanillaFlightWithoutDmzs;
    }

    public static float strength(double speed, double threshold) {
        if (!Double.isFinite(speed) || !(threshold > 0) || speed < threshold) return 0f;
        return (float) Math.min(1.0, STRENGTH_AT_THRESHOLD + (1 - STRENGTH_AT_THRESHOLD) * (speed - threshold) / threshold);
    }

    static double fallFor(double speed, double extraFall) {
        double fastest = FASTEST_FALL + extraFall / (1 - DRAG);
        if (speed >= fastest) return Double.POSITIVE_INFINITY;
        double ticks = Math.log(1 - speed / fastest) / Math.log(DRAG);
        return fastest * ticks - speed * DRAG / (1 - DRAG);
    }

    public static double load(int worn, int suits) {
        if (worn <= 0) return 0;
        return suits <= 0 ? 1 : Math.min(1.0, worn / (double) suits);
    }

    public static double landingSpeed(double light, double heavy, double load) {
        return light - (light - Math.min(light, heavy)) * load;
    }

    public static int crouchTicks(float strength) {
        return 4 + Math.round(6 * clamp(strength));
    }

    public static double ringRadius(float strength) {
        return 1.5 + 2.0 * clamp(strength);
    }

    public static double heavier(double amount, double load) {
        return amount * (1 + HEAVY_REACH * load);
    }

    public static float deeper(float pitch, double load) {
        return (float) (pitch - HEAVY_PITCH * load);
    }

    private static float clamp(float s) {
        return Float.isFinite(s) ? Math.max(0f, Math.min(1f, s)) : 0f;
    }
}
