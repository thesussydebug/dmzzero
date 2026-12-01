package com.dmzzero.hud;

public final class BarColor {
    static final int DIMMEST = 110;

    private BarColor() {
    }

    public static int visible(int rgb) {
        int r = rgb >> 16 & 0xFF, g = rgb >> 8 & 0xFF, b = rgb & 0xFF;
        int lift = Math.max(0, DIMMEST - Math.max(r, Math.max(g, b)));
        return (r + lift) << 16 | (g + lift) << 8 | (b + lift);
    }
}
