package com.dmzzero.magic;

import java.util.List;
import java.util.function.Predicate;

public final class SpellMath {
    public static final int NONE = -1;
    public static final int CAST = 0;
    public static final int NEXT = 1;
    public static final int RELEASE = 2;
    public static final int PRESS_GAP = 1;

    private SpellMath() {
    }

    public static int key(boolean action, boolean nextChord, boolean secondFunction) {
        if (nextChord) return NEXT;
        return action && !secondFunction ? CAST : NONE;
    }

    public static String selected(List<String> ids, Predicate<String> on, String saved) {
        if (saved != null && ids.contains(saved) && on.test(saved)) return saved;
        for (String id : ids) if (on.test(id)) return id;
        return null;
    }

    public static String next(List<String> ids, Predicate<String> on, String current) {
        int start = current == null ? -1 : ids.indexOf(current);
        for (int i = 1; i <= ids.size(); i++) {
            String id = ids.get(Math.floorMod(start + i, ids.size()));
            if (on.test(id)) return id;
        }
        return null;
    }

    public static float cost(float maxKi, double share) {
        if (!Float.isFinite(maxKi) || !Double.isFinite(share) || maxKi <= 0 || share <= 0) return 0f;
        return (float) (maxKi * share);
    }

    public static boolean affords(float current, float cost) {
        return Float.isFinite(current) && current >= cost;
    }

    public static boolean samePress(Long last, long now, int gapTicks) {
        return last != null && now >= last && now - last < gapTicks;
    }
}
