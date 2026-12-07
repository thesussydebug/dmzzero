package com.dmzzero.hud;

import net.minecraft.SharedConstants;

import java.util.Locale;

public final class FusionClock {
    private int seen = -1;
    private long seenAt;
    private int longest;

    public int left(int timer, long now) {
        if (timer <= 0) {
            reset();
            return 0;
        }
        if (timer != seen) {
            if (seen < 0 || timer > seen) longest = timer;
            seen = timer;
            seenAt = now;
        }
        return (int) Math.max(0, timer - Math.max(0, now - seenAt));
    }

    public void reset() {
        seen = -1;
        longest = 0;
    }

    public int longest() {
        return longest;
    }

    public static float share(int left, int total) {
        if (total <= 0) return 0f;
        return Math.max(0f, Math.min(1f, left / (float) total));
    }

    public static String text(int ticks) {
        int seconds = Math.max(0, (ticks + SharedConstants.TICKS_PER_SECOND - 1) / SharedConstants.TICKS_PER_SECOND);
        return seconds / 60 + ":" + String.format(Locale.ROOT, "%02d", seconds % 60);
    }
}
