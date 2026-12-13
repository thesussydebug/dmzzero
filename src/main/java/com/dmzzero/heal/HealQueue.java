package com.dmzzero.heal;

import it.unimi.dsi.fastutil.ints.IntArrays;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.IntPredicate;
import java.util.function.LongPredicate;
import java.util.function.LongToDoubleFunction;

public final class HealQueue {
    private static final int INITIAL_CAPACITY = 16;
    private static final int NO_SLOT = -1;
    private static final int NOBODY_KNOWN = 0;

    public record Entry(long pos, int original, int left, long due, UUID by) {
    }

    public record Tally(Map<UUID, Integer> byPlayer, int unknown) {
        public int total() {
            return unknown + byPlayer.values().stream().mapToInt(Integer::intValue).sum();
        }
    }

    private final Long2IntOpenHashMap slotOf = new Long2IntOpenHashMap();
    private long[] pos;
    private int[] original;
    private int[] left;
    private long[] due;
    private long[] damageOrder;
    private int[] ownerNumber;
    private final List<UUID> owners = new ArrayList<>();
    private final Object2IntOpenHashMap<UUID> ownerIndex = new Object2IntOpenHashMap<>();
    private UUID lastInternedOwner;
    private int lastInternedIndex;
    private int[] heapAt;
    private int[] heap;
    private int size;
    private long nextDamageOrder;

    public HealQueue() {
        slotOf.defaultReturnValue(NO_SLOT);
        allocate(INITIAL_CAPACITY);
    }

    public boolean record(long p, int originalState, int leftState, long dueAt, UUID by) {
        int s = slotOf.get(p);
        if (s >= 0) originalState = original[s];
        boolean backToOriginal = originalState == leftState;
        if (backToOriginal) {
            if (s >= 0) remove(s);
            return false;
        }
        if (s >= 0) {
            left[s] = leftState;
            due[s] = dueAt;
            damageOrder[s] = nextDamageOrder++;
            ownerNumber[s] = intern(by);
            resift(heapAt[s]);
        } else {
            add(p, originalState, leftState, dueAt, by);
        }
        return true;
    }

    public UUID ownerOf(long p) {
        int s = slotOf.get(p);
        return s < 0 ? null : ownerAt(s);
    }

    public Tally tally(LongPredicate where) {
        int[] counts = new int[owners.size() + 1];
        for (int s = 0; s < size; s++) {
            if (where.test(pos[s])) counts[ownerNumber[s]]++;
        }
        Map<UUID, Integer> byPlayer = new HashMap<>();
        for (int i = 1; i < counts.length; i++) {
            if (counts[i] > 0) byPlayer.put(owners.get(i - 1), counts[i]);
        }
        return new Tally(byPlayer, counts[NOBODY_KNOWN]);
    }

    public boolean pending(long p) {
        return slotOf.containsKey(p);
    }

    public long[] positions(LongPredicate where, int max) {
        long[] out = new long[Math.max(0, Math.min(size, max))];
        int n = 0;
        for (int s = 0; s < size && n < out.length; s++) {
            if (where.test(pos[s])) out[n++] = pos[s];
        }
        return n == out.length ? out : Arrays.copyOf(out, n);
    }

    public int size() {
        return size;
    }

    public List<Entry> due(long now, int max) {
        List<Entry> out = new ArrayList<>();
        while (out.size() < max && size > 0 && due[heap[0]] <= now) {
            int s = heap[0];
            out.add(entry(s));
            remove(s);
        }
        return out;
    }

    public Entry next(long now) {
        if (size == 0 || due[heap[0]] > now) return null;
        int s = heap[0];
        Entry e = entry(s);
        remove(s);
        return e;
    }

    public void postpone(Entry e, long dueAt) {
        boolean damagedAgainSince = pending(e.pos());
        if (damagedAgainSince) return;
        add(e.pos(), e.original(), e.left(), dueAt, e.by());
    }

    public boolean waitBelow(Entry e, long below, long now, int minWait) {
        int under = slotOf.get(below);
        if (under < 0) return false;
        postpone(e, Math.max(now + minWait, due[under]));
        return true;
    }

    public boolean landed(long p, int leftState) {
        int s = slotOf.get(p);
        if (s < 0) return false;
        if (original[s] == leftState) remove(s);
        else left[s] = leftState;
        return true;
    }

    public long dueOf(long p) {
        int s = slotOf.get(p);
        return s < 0 ? Long.MAX_VALUE : due[s];
    }

    public int originalOf(long p) {
        int s = slotOf.get(p);
        return s < 0 ? -1 : original[s];
    }

    public Entry take(long p) {
        int s = slotOf.get(p);
        if (s < 0) return null;
        Entry e = entry(s);
        remove(s);
        return e;
    }

    public boolean forget(long p, int originalState) {
        int s = slotOf.get(p);
        if (s < 0 || original[s] != originalState) return false;
        remove(s);
        return true;
    }

    public long[] letGo(int count, LongToDoubleFunction distance) {
        double[] far = new double[size];
        for (int s = 0; s < size; s++) far[s] = distance.applyAsDouble(pos[s]);
        int[] picked = HealMath.largest(far, size, count);
        long[] gone = new long[picked.length];
        for (int i = 0; i < picked.length; i++) gone[i] = pos[picked[i]];
        for (long p : gone) take(p);
        return gone;
    }

    public int hurry(long now) {
        int[] order = sorted();
        for (int s : order) {
            due[s] = Math.min(due[s], now);
            damageOrder[s] = nextDamageOrder++;
        }
        rebuildHeap(order);
        return size;
    }

    private void rebuildHeap(int[] order) {
        for (int i = 0; i < size; i++) place(i, order[i]);
    }

    public int hurry(long now, UUID by) {
        int owner = by == null ? NOBODY_KNOWN : ownerIndex.getInt(by);
        if (owner == NOBODY_KNOWN) return 0;
        return hurrySlots(now, s -> ownerNumber[s] == owner);
    }

    public int hurryWithin(long now, LongPredicate where) {
        return hurrySlots(now, s -> where.test(pos[s]));
    }

    private int hurrySlots(long now, IntPredicate slot) {
        int n = 0;
        for (int s : sorted()) {
            if (!slot.test(s)) continue;
            n++;
            if (due[s] <= now) continue;
            due[s] = now;
            damageOrder[s] = nextDamageOrder++;
            resift(heapAt[s]);
        }
        return n;
    }

    public void clear() {
        slotOf.clear();
        slotOf.trim();
        size = 0;
        allocate(INITIAL_CAPACITY);
        forgetOwners();
    }

    private void allocate(int capacity) {
        pos = new long[capacity];
        original = new int[capacity];
        left = new int[capacity];
        due = new long[capacity];
        damageOrder = new long[capacity];
        ownerNumber = new int[capacity];
        heapAt = new int[capacity];
        heap = new int[capacity];
    }

    public List<Entry> all() {
        List<Entry> out = new ArrayList<>(size);
        for (int s : sorted()) out.add(entry(s));
        return out;
    }

    public Snapshot snapshot() {
        return new Snapshot(Arrays.copyOf(pos, size), Arrays.copyOf(original, size), Arrays.copyOf(left, size), Arrays.copyOf(due, size),
                Arrays.copyOf(damageOrder, size), Arrays.copyOf(ownerNumber, size), List.copyOf(owners));
    }

    public static final class Snapshot {
        private final long[] pos;
        private final int[] original;
        private final int[] left;
        private final long[] due;
        private final long[] damageOrder;
        private final int[] ownerNumber;
        private final List<UUID> owners;

        private Snapshot(long[] pos, int[] original, int[] left, long[] due, long[] damageOrder, int[] ownerNumber, List<UUID> owners) {
            this.pos = pos;
            this.original = original;
            this.left = left;
            this.due = due;
            this.damageOrder = damageOrder;
            this.ownerNumber = ownerNumber;
            this.owners = owners;
        }

        public int size() {
            return pos.length;
        }

        public List<Entry> sorted() {
            int[] order = sortedSlots(pos.length, due, damageOrder);
            List<Entry> out = new ArrayList<>(order.length);
            for (int s : order) out.add(new Entry(pos[s], original[s], left[s], due[s], ownerFrom(owners, ownerNumber[s])));
            return out;
        }
    }

    public long nextDue() {
        return size == 0 ? Long.MAX_VALUE : due[heap[0]];
    }

    int tickets() {
        return size;
    }

    private Entry entry(int s) {
        return new Entry(pos[s], original[s], left[s], due[s], ownerAt(s));
    }

    private UUID ownerAt(int s) {
        return ownerFrom(owners, ownerNumber[s]);
    }

    private static UUID ownerFrom(List<UUID> owners, int placePlusOne) {
        return placePlusOne == NOBODY_KNOWN ? null : owners.get(placePlusOne - 1);
    }

    private int intern(UUID by) {
        if (by == null) return NOBODY_KNOWN;
        if (by == lastInternedOwner) return lastInternedIndex;
        int index = ownerIndex.getInt(by);
        if (index == NOBODY_KNOWN) {
            owners.add(by);
            index = owners.size();
            ownerIndex.put(by, index);
        }
        lastInternedOwner = by;
        lastInternedIndex = index;
        return index;
    }

    private void forgetOwners() {
        owners.clear();
        ownerIndex.clear();
        lastInternedOwner = null;
    }

    private void add(long p, int originalState, int leftState, long dueAt, UUID by) {
        if (size == pos.length) grow();
        int s = size++;
        pos[s] = p;
        original[s] = originalState;
        left[s] = leftState;
        due[s] = dueAt;
        damageOrder[s] = nextDamageOrder++;
        ownerNumber[s] = intern(by);
        slotOf.put(p, s);
        place(s, s);
        up(s);
    }

    private void remove(int s) {
        takeOutOfHeap(s);
        slotOf.remove(pos[s]);
        fillHole(s);
        if (size == 0) forgetOwners();
    }

    private void takeOutOfHeap(int s) {
        int i = heapAt[s], lastAt = size - 1;
        int moved = heap[lastAt];
        size--;
        if (i != lastAt) {
            place(i, moved);
            resift(i);
        }
    }

    private void fillHole(int s) {
        int last = size;
        if (s == last) return;
        pos[s] = pos[last];
        original[s] = original[last];
        left[s] = left[last];
        due[s] = due[last];
        damageOrder[s] = damageOrder[last];
        ownerNumber[s] = ownerNumber[last];
        place(heapAt[last], s);
        slotOf.put(pos[s], s);
    }

    private void grow() {
        int n = pos.length * 2;
        pos = Arrays.copyOf(pos, n);
        original = Arrays.copyOf(original, n);
        left = Arrays.copyOf(left, n);
        due = Arrays.copyOf(due, n);
        damageOrder = Arrays.copyOf(damageOrder, n);
        ownerNumber = Arrays.copyOf(ownerNumber, n);
        heapAt = Arrays.copyOf(heapAt, n);
        heap = Arrays.copyOf(heap, n);
    }

    private int[] sorted() {
        return sortedSlots(size, due, damageOrder);
    }

    private static int[] sortedSlots(int count, long[] due, long[] damageOrder) {
        int[] order = new int[count];
        for (int i = 0; i < count; i++) order[i] = i;
        IntArrays.quickSort(order, (a, b) -> compare(due, damageOrder, a, b));
        return order;
    }

    private int compare(int a, int b) {
        return compare(due, damageOrder, a, b);
    }

    private static int compare(long[] due, long[] damageOrder, int a, int b) {
        int byDue = Long.compare(due[a], due[b]);
        return byDue != 0 ? byDue : Long.compare(damageOrder[a], damageOrder[b]);
    }

    private void place(int i, int s) {
        heap[i] = s;
        heapAt[s] = i;
    }

    private void resift(int i) {
        if (i > 0 && compare(heap[i], heap[(i - 1) / 2]) < 0) up(i);
        else down(i);
    }

    private void up(int i) {
        int s = heap[i];
        while (i > 0) {
            int parent = (i - 1) / 2;
            if (compare(s, heap[parent]) >= 0) break;
            place(i, heap[parent]);
            i = parent;
        }
        place(i, s);
    }

    private void down(int i) {
        int s = heap[i];
        while (true) {
            int child = 2 * i + 1;
            if (child >= size) break;
            if (child + 1 < size && compare(heap[child + 1], heap[child]) < 0) child++;
            if (compare(heap[child], s) >= 0) break;
            place(i, heap[child]);
            i = child;
        }
        place(i, s);
    }
}
