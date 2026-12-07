package com.dmzzero.beam;

public final class BeamCancelMath {
    public static final int DROP = -1;
    public static final int COOLDOWN_TICKS = 10;
    public static final long NEVER_USED = -1;

    private BeamCancelMath() {
    }

    public static int lifeFor(int tickCount, boolean firing) {
        return firing ? tickCount : DROP;
    }

    public static boolean ready(long now, long lastUse) {
        return lastUse < 0 || now - lastUse >= COOLDOWN_TICKS;
    }
}
