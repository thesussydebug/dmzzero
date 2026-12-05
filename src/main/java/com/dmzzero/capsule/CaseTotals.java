package com.dmzzero.capsule;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.StringJoiner;

public final class CaseTotals {
    private static final List<String> ORDER = List.of("STR", "SKP", "RES", "VIT", "PWR", "ENE");

    private final Map<String, Long> points = new LinkedHashMap<>();

    public void add(String stats, int each, int count) {
        if (stats == null || each <= 0 || count <= 0) return;
        for (String stat : stats.split("[,;\\s]+")) {
            if (!stat.isBlank()) points.merge(stat.trim().toUpperCase(Locale.ROOT), (long) each * count, Long::sum);
        }
    }

    public boolean isEmpty() {
        return points.isEmpty();
    }

    public String text() {
        List<String> stats = new ArrayList<>(points.keySet());
        stats.sort((a, b) -> Integer.compare(rank(a), rank(b)));
        StringJoiner out = new StringJoiner(", ");
        for (String stat : stats) out.add("+" + points.get(stat) + " " + stat);
        return out.toString();
    }

    private static int rank(String stat) {
        int i = ORDER.indexOf(stat);
        return i < 0 ? ORDER.size() : i;
    }
}
