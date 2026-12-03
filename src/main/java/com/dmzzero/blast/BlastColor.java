package com.dmzzero.blast;

import java.util.Locale;
import java.util.regex.Pattern;

public final class BlastColor {
    public static final int NONE = -1;
    public static final String AURA = "aura";
    private static final Pattern HEX = Pattern.compile("#?[0-9a-fA-F]{6}");

    private BlastColor() {
    }

    public static int parse(String hex) {
        if (hex == null || !HEX.matcher(hex.trim()).matches()) return NONE;
        String digits = hex.trim();
        return Integer.parseInt(digits.startsWith("#") ? digits.substring(1) : digits, 16);
    }

    public static String hex(int rgb) {
        return String.format(Locale.ROOT, "#%06X", rgb & 0xFFFFFF);
    }

    public static boolean valid(Object setting) {
        return setting instanceof String s && (s.equals(AURA) || parse(s) != NONE);
    }

    public static int or(String hex, int fallback) {
        int rgb = parse(hex);
        return rgb == NONE ? fallback : rgb;
    }
}
