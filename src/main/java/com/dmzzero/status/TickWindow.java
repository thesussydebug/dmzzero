package com.dmzzero.status;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

public final class TickWindow {
    public record Part(String name, double ms) {
    }

    public record Report(int ticks, double totalMs, double wholeMs, List<Part> parts) {
    }

    private final List<String> names = new ArrayList<>();
    private long[] current = new long[0];
    private long[] finished = new long[0];
    private long currentWhole;
    private long finishedWhole;
    private int ticks;
    private int finishedTicks;

    public synchronized int id(String name) {
        int at = names.indexOf(name);
        if (at >= 0) return at;
        names.add(name);
        current = Arrays.copyOf(current, names.size());
        return names.size() - 1;
    }

    public synchronized List<String> names() {
        return List.copyOf(names);
    }

    public void add(int id, long nanos) {
        long[] now = current;
        if (id >= 0 && id < now.length) now[id] += nanos;
    }

    public synchronized void whole(long nanos) {
        currentWhole += nanos;
    }

    public synchronized void endTick(int windowTicks) {
        ticks++;
        if (ticks < windowTicks) return;
        finished = current;
        finishedWhole = currentWhole;
        finishedTicks = ticks;
        current = new long[names.size()];
        currentWhole = 0;
        ticks = 0;
    }

    public synchronized Report report() {
        boolean done = finishedTicks > 0;
        long[] nanos = done ? finished : current;
        long whole = done ? finishedWhole : currentWhole;
        int over = done ? finishedTicks : ticks;
        List<Part> parts = new ArrayList<>();
        double total = 0;
        for (int i = 0; i < nanos.length && over > 0; i++) {
            if (nanos[i] <= 0) continue;
            double ms = nanos[i] / 1e6 / over;
            parts.add(new Part(names.get(i), ms));
            total += ms;
        }
        parts.sort(Comparator.comparingDouble(Part::ms).reversed());
        return new Report(over, total, over > 0 ? whole / 1e6 / over : 0, List.copyOf(parts));
    }

    public synchronized void clear() {
        current = new long[names.size()];
        finished = new long[0];
        currentWhole = 0;
        finishedWhole = 0;
        ticks = 0;
        finishedTicks = 0;
    }
}
