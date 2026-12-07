package com.dmzzero.smash;

import com.dmzzero.beam.BeamMath.V;

public final class SmashMath {
    public static final int DOWN = 0, UP = 1, NORTH = 2, SOUTH = 3, WEST = 4, EAST = 5;
    public static final int WATCH_TICKS = 40;
    private static final double HIT_SPEED_SHARE = 0.6;
    private static final double STOPPED_SPEED_SHARE = 0.4;

    private SmashMath() {
    }

    public static boolean launches(V knock, double minSpeed) {
        double speed = knock.length();
        return Double.isFinite(speed) && speed >= minSpeed;
    }

    public static boolean impact(double before, double now, boolean collided, double minSpeed) {
        if (!collided || !Double.isFinite(before) || !Double.isFinite(now)) return false;
        return before >= minSpeed * HIT_SPEED_SHARE && now <= before * STOPPED_SPEED_SHARE;
    }

    public static final class Watch {
        public static final int NONE = 0, WALL = 1, FLOOR = 2;
        private double before;
        private double last;
        private boolean wallBefore, floorBefore;
        private double speed;

        public Watch(double launchSpeed) {
            this.last = launchSpeed;
        }

        public int tick(double moved, boolean wall, boolean floor, double minSpeed) {
            boolean anyWall = wall || wallBefore, anyFloor = floor || floorBefore;
            int hit = NONE;
            if (impact(last, moved, anyWall || anyFloor, minSpeed)) {
                hit = anyWall ? WALL : FLOOR;
                speed = Math.max(before, last);
            }
            before = last;
            last = moved;
            wallBefore = wall;
            floorBefore = floor;
            return hit;
        }

        public double speed() {
            return speed;
        }
    }

    public static int face(V move, boolean horizontal) {
        if (horizontal) {
            if (Math.abs(move.x()) >= Math.abs(move.z())) return move.x() >= 0 ? EAST : WEST;
            return move.z() >= 0 ? SOUTH : NORTH;
        }
        return move.y() <= 0 ? DOWN : UP;
    }

    public static int power(double speed, double minSpeed) {
        if (speed >= minSpeed * 2.5) return 3;
        if (speed >= minSpeed * 1.6) return 2;
        return 1;
    }

    public static int crackCount(int power) {
        return switch (power) {
            case 3 -> 14;
            case 2 -> 9;
            default -> 5;
        };
    }

    public static double crackRadius(int power) {
        return 0.5 + power;
    }

    public static int breakCap(int power) {
        return switch (power) {
            case 3 -> 9;
            case 2 -> 5;
            default -> 2;
        };
    }

    public static boolean degrades(int power) {
        return power >= 2;
    }

    public static float shake(int power) {
        return 0.15f + 0.2f * power;
    }

    public static int crackId(int n) {
        return -(2_130_000_001 + Math.floorMod(n, 17_000_000));
    }
}
