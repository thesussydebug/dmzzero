package com.dmzzero.compat;

public final class UltimineMath {
    private UltimineMath() {
    }

    public static int extra(double strength, int perBlock, int max) {
        if (strength <= 0 || perBlock <= 0 || max <= 0) return 0;
        return (int) Math.min(max, Math.floor(strength / perBlock));
    }
}
