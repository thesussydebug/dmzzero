package com.dmzzero.capsule;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;

import javax.annotation.Nullable;

// the rules for what a capsule case saves, on plain tags: one entry per filled compartment, with the capsule and an int
// amount. CaseContents turns the entries into stacks
public final class CaseStore {
    public static final int COMPARTMENTS = 12;
    public static final int MAX_STACK = 64;
    /** For {@link #spread}: a compartment with some other capsule in it. */
    public static final int OTHER = -1;
    private static final String CAPSULES = "capsules";
    private static final String COMPARTMENT = "compartment";
    private static final String CAPSULE = "capsule";
    private static final String AMOUNT = "amount";

    private CaseStore() {
    }

    /** The entries in a case's tag, as they were saved. */
    public static ListTag list(@Nullable CompoundTag tag) {
        return tag == null ? new ListTag() : tag.getList(CAPSULES, Tag.TAG_COMPOUND);
    }

    /** Saves the entries, or drops the key when there are none, so an emptied case is like a new one. */
    public static void put(CompoundTag tag, ListTag list) {
        if (list.isEmpty()) tag.remove(CAPSULES);
        else tag.put(CAPSULES, list);
    }

    public static CompoundTag entry(int compartment, CompoundTag capsule, int amount) {
        CompoundTag entry = new CompoundTag();
        entry.putInt(COMPARTMENT, compartment);
        entry.put(CAPSULE, capsule);
        entry.putInt(AMOUNT, amount);
        return entry;
    }

    /** Each compartment's entry, null for an empty one. The first entry for a compartment counts; others are left out. */
    public static CompoundTag[] byCompartment(ListTag list) {
        CompoundTag[] entries = new CompoundTag[COMPARTMENTS];
        for (int i = 0; i < list.size(); i++) {
            CompoundTag entry = list.getCompound(i);
            int compartment = entry.contains(COMPARTMENT, Tag.TAG_ANY_NUMERIC) ? entry.getInt(COMPARTMENT) : -1;
            if (compartment < 0 || compartment >= COMPARTMENTS || entries[compartment] != null) continue;
            if (entry.getInt(AMOUNT) > 0) entries[compartment] = entry;
        }
        return entries;
    }

    public static CompoundTag capsule(CompoundTag entry) {
        return entry.getCompound(CAPSULE);
    }

    /** How many capsules the entry counts for, never more than one stack of them. */
    public static int amount(CompoundTag entry, int maxStack) {
        return Math.max(0, Math.min(entry.getInt(AMOUNT), limit(maxStack)));
    }

    /** What one compartment holds of a capsule that stacks to maxStack. */
    public static int limit(int maxStack) {
        return Math.min(maxStack, MAX_STACK);
    }

    /**
     * How many of the offered capsules go into each compartment: first on top of the same kind, then into empty ones.
     * held is what's there of that kind, or {@link #OTHER}.
     */
    public static int[] spread(int[] held, int limit, int offered) {
        int[] added = new int[held.length];
        int left = Math.max(0, offered);
        for (boolean empties : new boolean[]{false, true}) {
            for (int i = 0; i < held.length; i++) {
                if (held[i] < 0 || (held[i] == 0) != empties) continue;
                added[i] = Math.min(left, Math.max(0, limit - held[i]));
                left -= added[i];
            }
        }
        return added;
    }
}
