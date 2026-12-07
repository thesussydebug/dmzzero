package com.dmzzero.gravity;

public final class FuelMath {
    private static final int CLEAR = 10;

    private FuelMath() {
    }

    public record Step(boolean warn, int secondsLeft, boolean warned) {
    }

    public static Step step(int before, int now, double burns, int mark, boolean warned) {
        if (!Double.isFinite(burns) || burns <= 0) return new Step(false, Integer.MAX_VALUE, false);
        int left = (int) Math.min(Integer.MAX_VALUE, Math.max(0, now) / burns);
        if (left > mark + CLEAR) return new Step(false, left, false);
        boolean warn = !warned && left <= mark && now < before;
        return new Step(warn, left, warned || warn);
    }
}
