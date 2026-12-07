package com.dmzzero.magic;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class RockMath {
    public static final int DEPTH = 2;
    private static final int SLOT_REACH = 3;
    private static final List<Off> SLOTS = ball();

    public record Off(int x, int y, int z) {
        int len2() {
            return x * x + y * y + z * z;
        }
    }

    private RockMath() {
    }

    public static boolean liftable(float hardness, double maxHardness, boolean blockEntity, boolean air, boolean fluid, boolean openAbove) {
        if (air || fluid || blockEntity || !openAbove) return false;
        if (!Float.isFinite(hardness) || !Double.isFinite(maxHardness)) return false;
        return hardness >= 0 && hardness <= maxHardness;
    }

    public static int wanted(long heldTicks, int max, int everyTicks) {
        if (max <= 1 || everyTicks <= 0 || heldTicks <= 0) return 1;
        return (int) Math.min(max, 1 + heldTicks / everyTicks);
    }

    public static int most(int base, int tier, int perTier, int cap) {
        long n = (long) base + (long) Math.max(0, perTier) * Math.max(0, tier);
        return (int) Math.max(1, Math.min(cap, n));
    }

    public static List<Off> pullOrder(int radius) {
        int r = Math.max(0, Math.min(radius, 6));
        List<Off> out = new ArrayList<>();
        for (int y = -DEPTH; y <= DEPTH; y++)
            for (int x = -r; x <= r; x++)
                for (int z = -r; z <= r; z++)
                    if (x * x + z * z <= r * r && (x != 0 || y != 0 || z != 0)) out.add(new Off(x, y, z));
        out.sort(Comparator.comparingInt((Off o) -> o.x * o.x + o.z * o.z + 4 * o.y * o.y)
                .thenComparing(Comparator.comparingInt(Off::y).reversed()).thenComparingInt(Off::x).thenComparingInt(Off::z));
        return out;
    }

    public static List<Off> slots(int count) {
        return count <= 0 ? List.of() : SLOTS.subList(0, Math.min(count, SLOTS.size()));
    }

    public static double radius(int count) {
        List<Off> s = slots(count);
        return s.isEmpty() ? 0 : Math.sqrt(s.get(s.size() - 1).len2());
    }

    public static double share(int count, int max, double full) {
        if (!Double.isFinite(full) || full <= 1 || max <= 1 || count <= 1) return 1;
        return 1 + (full - 1) * (Math.min(count, max) - 1) / (double) (max - 1);
    }

    private static List<Off> ball() {
        List<Off> out = new ArrayList<>();
        int r = SLOT_REACH;
        for (int x = -r; x <= r; x++)
            for (int y = -r; y <= r; y++)
                for (int z = -r; z <= r; z++)
                    if (x * x + y * y + z * z <= r * r) out.add(new Off(x, y, z));
        out.sort(Comparator.comparingInt(Off::len2).thenComparing(Comparator.comparingInt(Off::y).reversed())
                .thenComparingInt(Off::x).thenComparingInt(Off::z));
        return List.copyOf(out);
    }
}
