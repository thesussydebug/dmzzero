package com.dmzzero.status;

import net.minecraft.SharedConstants;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.Locale;
import java.util.stream.Collectors;

public final class StatusText {
    private StatusText() {
    }

    public static String ms(double ms) {
        if (ms <= 0) return "0";
        if (ms < 0.005) return "<0.01";
        return String.format(Locale.ROOT, "%.2f", ms);
    }

    public static String percent(double part, double whole) {
        if (part <= 0 || whole <= 0) return "0%";
        long p = Math.round(part / whole * 100);
        return p < 1 ? "<1%" : p + "%";
    }

    public static String seconds(int ticks) {
        return BigDecimal.valueOf(ticks).divide(BigDecimal.valueOf(SharedConstants.TICKS_PER_SECOND)).stripTrailingZeros().toPlainString();
    }

    public static String names(Collection<String> names) {
        return names.stream().sorted(String.CASE_INSENSITIVE_ORDER).collect(Collectors.joining(", "));
    }
}
