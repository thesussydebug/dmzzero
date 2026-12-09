package com.dmzzero.client;

public final class FrameRate {
    static final int SLOW_SECONDS = 3;
    static final int FAST_SECONDS = 5;
    static final int MARGIN = 5;

    private int slow;
    private int fast;
    private boolean thin;

    public boolean update(int fps, int target) {
        if (target <= 0) {
            reset();
            return false;
        }
        if (fps < target) {
            slow++;
            fast = 0;
        } else if (fps >= target + MARGIN) {
            fast++;
            slow = 0;
        } else {
            slow = 0;
            fast = 0;
        }
        if (!thin && slow >= SLOW_SECONDS) thin = true;
        else if (thin && fast >= FAST_SECONDS) thin = false;
        return thin;
    }

    public boolean thin() {
        return thin;
    }

    public void reset() {
        slow = 0;
        fast = 0;
        thin = false;
    }

    public static int half(int n, boolean thin) {
        return thin ? (n + 1) / 2 : n;
    }
}
