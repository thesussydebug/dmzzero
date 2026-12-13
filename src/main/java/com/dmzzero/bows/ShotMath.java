package com.dmzzero.bows;

import java.util.HashMap;
import java.util.Map;

public final class ShotMath {
    static final double FULL_DRAW = 3.0;
    static final int COOLDOWN = 10;
    private static final int PRUNE_AT = 256;

    private ShotMath() {
    }

    public static double bonus(double melee, double share, double speed) {
        if (!Double.isFinite(melee) || !Double.isFinite(share) || !(melee > 0) || !(share > 0) || !(speed > 0)) return 0;
        return melee * share * Math.min(1, speed / FULL_DRAW);
    }

    public static final class Gate {
        private final Map<Integer, Long> last = new HashMap<>();

        public boolean take(int target, long tick) {
            Long before = last.get(target);
            if (before != null && tick - before < COOLDOWN) return false;
            if (last.size() >= PRUNE_AT) last.values().removeIf(t -> tick - t >= COOLDOWN);
            last.put(target, tick);
            return true;
        }

        public void clear() {
            last.clear();
        }

        int size() {
            return last.size();
        }
    }
}
