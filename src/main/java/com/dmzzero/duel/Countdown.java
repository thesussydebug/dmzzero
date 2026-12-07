package com.dmzzero.duel;

import net.minecraft.SharedConstants;

public final class Countdown {
    public static final int TICKS = 60;
    public static final int FIGHT = 0;
    public static final int NOTHING_NEW = -1;
    private static final int FIRST_CALL = TICKS / SharedConstants.TICKS_PER_SECOND;
    private final long start;
    private int lastCalled = FIRST_CALL + 1;

    public Countdown(long start) {
        this.start = start;
    }

    public static long secondsLeft(long ticks) {
        return (ticks + SharedConstants.TICKS_PER_SECOND - 1) / SharedConstants.TICKS_PER_SECOND;
    }

    public boolean running(long now) {
        return now - start < TICKS;
    }

    public int count(long now) {
        return (int) (FIRST_CALL - (now - start) / SharedConstants.TICKS_PER_SECOND);
    }

    public long end() {
        return start + TICKS;
    }

    public int announce(long now) {
        if (!running(now)) {
            if (lastCalled == FIGHT) return NOTHING_NEW;
            lastCalled = FIGHT;
            return FIGHT;
        }
        int call = count(now);
        if (call >= lastCalled) return NOTHING_NEW;
        lastCalled = call;
        return call;
    }
}
