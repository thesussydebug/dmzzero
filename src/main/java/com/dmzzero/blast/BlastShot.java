package com.dmzzero.blast;

public enum BlastShot {
    BALL, LASER, SPREAD;

    public static BlastShot of(BlastTap tap) {
        return switch (tap) {
            case LASER -> LASER;
            case SPREAD -> SPREAD;
            default -> BALL;
        };
    }
}
