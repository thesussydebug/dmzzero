package com.dmzzero.compat;

public final class WaystoneMath {
    private WaystoneMath() {
    }

    public static float kiCost(int levels, float maxKi, double perLevel) {
        if (levels <= 0 || maxKi <= 0f || perLevel <= 0.0) return 0f;
        return (float) Math.min(maxKi, levels * perLevel * maxKi);
    }
}
