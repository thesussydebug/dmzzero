package com.dmzzero.pattern;

public final class PatternMath {
    public static final int MAX_PICKS = 100;

    private PatternMath() {
    }

    public static boolean isPattern(String namespace, String path) {
        return "dragonminez".equals(namespace) && path.startsWith("pattern_") && !"pattern_station".equals(path);
    }

    public static int addPicks(int have, int add) {
        long sum = (long) Math.max(0, have) + Math.max(0, add);
        return (int) Math.min(MAX_PICKS, sum);
    }
}
