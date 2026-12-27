package com.dmzzero.blast;

import java.util.Locale;
import java.util.regex.Pattern;

public final class BlastColor {
    public static final int NONE = -1;
    public static final String AURA = "aura";
    private static final double DEEPER = 2;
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
        return AURA.equals(setting) || isHex(setting);
    }

    public static boolean isHex(Object setting) {
        return setting instanceof String s && parse(s) != NONE;
    }

    public static int or(String hex, int fallback) {
        int rgb = parse(hex);
        return rgb == NONE ? fallback : rgb;
    }

    public static int deep(int rgb) {
        int red = rgb >> 16 & 0xFF, green = rgb >> 8 & 0xFF, blue = rgb & 0xFF;
        int most = Math.max(red, Math.max(green, blue)), least = Math.min(red, Math.min(green, blue));
        double by = most == least ? 1 : Math.min(DEEPER, (double) most / (most - least));
        return deeper(red, most, by) << 16 | deeper(green, most, by) << 8 | deeper(blue, most, by);
    }

    private static int deeper(int channel, int most, double by) {
        return (int) Math.round(most - (most - channel) * by);
    }
}
