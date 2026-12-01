package com.dmzzero.bows;

public final class DrawMath {
    private DrawMath() {
    }

    public static int extra(int tick, double factor) {
        double more = factor - 1;
        if (!(more > 0)) return 0;
        return (int) (Math.floor((tick + 1.0) * more) - Math.floor(tick * more));
    }
}
