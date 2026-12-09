package com.dmzzero.senzu;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;

import java.util.Objects;

public final class BagTake {
    private static final String ITEMS = "Items";
    private static final String COUNT = "Count";

    private BagTake() {
    }

    static boolean same(CompoundTag saved, CompoundTag kind) {
        return saved.getString("id").equals(kind.getString("id")) && Objects.equals(saved.get("tag"), kind.get("tag"));
    }

    public static boolean fromDmzBag(CompoundTag bag, CompoundTag kind) {
        ListTag items = bag.getList(ITEMS, Tag.TAG_COMPOUND);
        for (int i = 0; i < items.size(); i++) {
            CompoundTag entry = items.getCompound(i);
            int count = entry.getByte(COUNT);
            if (count <= 0 || !same(entry, kind)) continue;
            if (count == 1) items.remove(i);
            else entry.putByte(COUNT, (byte) (count - 1));
            if (items.isEmpty()) bag.remove(ITEMS);
            return true;
        }
        return false;
    }

    public static boolean fromBottomless(CompoundTag bag, CompoundTag kind) {
        for (int i = 0; i < BeanStore.size(bag); i++) {
            if (BeanStore.amount(bag, i) > 0 && same(BeanStore.bean(bag, i), kind)) return BeanStore.remove(bag, i, 1) == 1;
        }
        return false;
    }
}
