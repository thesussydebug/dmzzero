package com.dmzzero.heal;

import net.minecraft.SharedConstants;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.UUID;

public final class HealMath {
    private static final int TICKS_PER_MINUTE = 1200;
    private static final int WISH_TIME_SLACK_FACTOR = 2;
    private static final int AVERAGE_MOVES_ONE_EIGHTH = 8;
    private static final int LET_GO_SHARE = 20;

    private HealMath() {
    }

    public static boolean restore(int current, int left, int original, boolean currentLooseFluid) {
        if (current == original) return false;
        boolean nothingBuiltThereSince = current == left || currentLooseFluid;
        return nothingBuiltThereSince;
    }

    public static int perTick(int perSecond) {
        return Math.max(1, (perSecond + SharedConstants.TICKS_PER_SECOND - 1) / SharedConstants.TICKS_PER_SECOND);
    }

    public static int rate(int perSecond, int wishPerSecond, boolean wished) {
        int normal = perTick(perSecond);
        return wished ? Math.max(normal, perTick(wishPerSecond)) : normal;
    }

    public static long due(long now, int minutes) {
        return now + (long) Math.max(0, minutes) * TICKS_PER_MINUTE;
    }

    public static long minutesUntil(long due, long now) {
        return Math.max(0, (due - now + TICKS_PER_MINUTE - 1) / TICKS_PER_MINUTE);
    }

    public static boolean room(boolean pending, int size, int max) {
        return pending || size < max;
    }

    public static boolean roomWith(boolean supportPending, int attached, int size, int max) {
        return size + attached + (supportPending ? 0 : 1) <= max;
    }

    public static int letGoBatch(int max) {
        return Math.max(1, max / LET_GO_SHARE);
    }

    public static int[] largest(double[] values, int n, int k) {
        int count = Math.max(0, Math.min(k, Math.min(n, values.length)));
        if (count == 0) return new int[0];
        PriorityQueue<Integer> kept = new PriorityQueue<>(count + 1, Comparator.comparingDouble(i -> values[i]));
        for (int i = 0; i < Math.min(n, values.length); i++) {
            kept.add(i);
            if (kept.size() > count) kept.poll();
        }
        return kept.stream().mapToInt(Integer::intValue).toArray();
    }

    public static long wishEnds(long now, int blocks, int perTick) {
        int rate = Math.max(1, perTick);
        return now + (long) WISH_TIME_SLACK_FACTOR * ((blocks + rate - 1) / rate) + TICKS_PER_MINUTE;
    }

    public static boolean late(long elapsedNanos, long blockNanos, long allowedNanos) {
        return elapsedNanos + blockNanos >= allowedNanos;
    }

    public static long blockAverage(long average, long latest) {
        return average + (latest - average) / AVERAGE_MOVES_ONE_EIGHTH;
    }

    public static List<Map.Entry<UUID, Integer>> ranked(Map<UUID, Integer> counts) {
        List<Map.Entry<UUID, Integer>> out = new ArrayList<>(counts.entrySet());
        out.sort(Map.Entry.<UUID, Integer>comparingByValue(Comparator.reverseOrder()).thenComparing(Map.Entry.comparingByKey()));
        return out;
    }

    public static long wishKeeps(long until, long now, int back) {
        return back > 0 ? Math.max(until, now + TICKS_PER_MINUTE) : until;
    }

    public static long allowance(long budgetNanos, int activeLastTick, long spentNanos) {
        long share = budgetNanos / Math.max(1, activeLastTick);
        return Math.max(0, Math.min(share, budgetNanos - spentNanos));
    }
}
