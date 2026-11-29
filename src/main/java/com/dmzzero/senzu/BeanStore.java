package com.dmzzero.senzu;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;

// what a bottomless bag holds: one entry per kind of bean with an int amount, newest first, at most MAX beans in all.
// dmz's own bag saves its beans as item stacks, whose count is a single byte
public final class BeanStore {
    public static final int MAX = Integer.MAX_VALUE;
    private static final String BEANS = "beans";
    private static final String BEAN = "bean";
    private static final String AMOUNT = "amount";

    private BeanStore() {
    }

    public static int size(CompoundTag bag) {
        return beans(bag).size();
    }

    public static CompoundTag bean(CompoundTag bag, int index) {
        return beans(bag).getCompound(index).getCompound(BEAN);
    }

    public static int amount(CompoundTag bag, int index) {
        return beans(bag).getCompound(index).getInt(AMOUNT);
    }

    public static int total(CompoundTag bag) {
        long sum = 0;
        for (int i = 0; i < size(bag); i++) sum += amount(bag, i);
        return (int) Math.min(sum, MAX);
    }

    /** Puts in as many of this bean as fit and returns how many that was. That kind moves to the front. */
    public static int add(CompoundTag bag, CompoundTag bean, int offered) {
        int fits = Math.min(Math.max(0, offered), MAX - total(bag));
        if (fits == 0) return 0;
        ListTag list = beans(bag);
        int held = 0;
        for (int i = 0; i < list.size(); i++) {
            if (list.getCompound(i).getCompound(BEAN).equals(bean)) {
                held = list.getCompound(i).getInt(AMOUNT);
                list.remove(i);
                break;
            }
        }
        CompoundTag entry = new CompoundTag();
        entry.put(BEAN, bean.copy());
        entry.putInt(AMOUNT, held + fits);
        list.add(0, entry);
        bag.put(BEANS, list);
        return fits;
    }

    /** Takes up to count beans out of the entry at index and returns how many came out. */
    public static int remove(CompoundTag bag, int index, int count) {
        ListTag list = beans(bag);
        if (index < 0 || index >= list.size()) return 0;
        CompoundTag entry = list.getCompound(index);
        int held = entry.getInt(AMOUNT);
        int taken = Math.min(Math.max(0, count), held);
        if (taken == held) list.remove(index);
        else entry.putInt(AMOUNT, held - taken);
        return taken;
    }

    private static ListTag beans(CompoundTag bag) {
        return bag.getList(BEANS, Tag.TAG_COMPOUND);
    }
}
