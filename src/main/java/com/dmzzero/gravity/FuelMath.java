package com.dmzzero.gravity;

// when a gravity device's star energy is nearly out
public final class FuelMath {
    // a device fed just enough to hover around the mark isn't warned about again until it's this far past it
    private static final int CLEAR = 10;

    private FuelMath() {
    }

    /** Whether to warn now, the whole seconds left, and whether the room has been warned. */
    public record Step(boolean warn, int secondsLeft, boolean warned) {
    }

    /** One second of a switched-on device. Energy that isn't falling isn't running out, however little there is. */
    public static Step step(int before, int now, double burns, int mark, boolean warned) {
        if (!Double.isFinite(burns) || burns <= 0) return new Step(false, Integer.MAX_VALUE, false);
        int left = (int) Math.min(Integer.MAX_VALUE, Math.max(0, now) / burns);
        if (left > mark + CLEAR) return new Step(false, left, false);
        boolean warn = !warned && left <= mark && now < before;
        return new Step(warn, left, warned || warn);
    }
}
