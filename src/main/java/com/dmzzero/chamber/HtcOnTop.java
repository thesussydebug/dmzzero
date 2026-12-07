package com.dmzzero.chamber;

import com.dmzzero.ZeroConfig;

import java.util.function.Supplier;

public final class HtcOnTop {
    private static final ThreadLocal<Boolean> DMZS_OWN = ThreadLocal.withInitial(() -> false);
    private static final boolean FALLBACK = false;

    private HtcOnTop() {
    }

    public static boolean on() {
        return !DMZS_OWN.get() && ZeroConfig.read(ZeroConfig.SERVER.htcOnTop, FALLBACK);
    }

    public static <T> T dmzsOwn(Supplier<T> read) {
        DMZS_OWN.set(true);
        try {
            return read.get();
        } finally {
            DMZS_OWN.set(false);
        }
    }
}
