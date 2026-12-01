package com.dmzzero.gravity;

public final class PullMath {
    public static final double FALL = 0.04;
    public static final double MAX_SPEED = 3.9;

    private PullMath() {
    }

    public static double fall(double speed, double gravity, double maxPull) {
        double times = Math.min(gravity, maxPull);
        if (!(times > 1) || speed <= -MAX_SPEED) return speed;
        return Math.max(-MAX_SPEED, speed - FALL * (times - 1));
    }
}
