package com.dmzzero.potential;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.player.Player;

import java.util.ArrayList;
import java.util.List;

public final class PotentialLog {
    public static final String KEY = "potentialLog";
    public static final int MAX = 20;
    private static final String ROOT = "dmzzero";

    public enum How {
        ROLL, AWAKENING, WISH, OP, ZENKAI
    }

    public record Entry(How how, int from, int to, String by, long at) {
    }

    private PotentialLog() {
    }

    public static void add(CompoundTag persisted, Entry entry) {
        CompoundTag root = persisted.getCompound(ROOT);
        ListTag list = root.getList(KEY, Tag.TAG_COMPOUND);
        CompoundTag e = new CompoundTag();
        e.putString("how", entry.how().name());
        e.putInt("from", entry.from());
        e.putInt("to", entry.to());
        if (!entry.by().isEmpty()) e.putString("by", entry.by());
        e.putLong("at", entry.at());
        list.add(e);
        while (list.size() > MAX) list.remove(0);
        root.put(KEY, list);
        persisted.put(ROOT, root);
    }

    public static List<Entry> read(CompoundTag persisted) {
        List<Entry> out = new ArrayList<>();
        for (Tag t : persisted.getCompound(ROOT).getList(KEY, Tag.TAG_COMPOUND)) {
            CompoundTag e = (CompoundTag) t;
            How how = how(e.getString("how"));
            if (how != null) out.add(new Entry(how, e.getInt("from"), e.getInt("to"), e.getString("by"), e.getLong("at")));
        }
        return out;
    }

    private static How how(String name) {
        for (How h : How.values()) if (h.name().equals(name)) return h;
        return null;
    }

    public static void add(Player player, How how, int from, int to, String by) {
        CompoundTag data = player.getPersistentData();
        CompoundTag persisted = data.getCompound(Player.PERSISTED_NBT_TAG);
        add(persisted, new Entry(how, from, to, by == null ? "" : by, System.currentTimeMillis()));
        data.put(Player.PERSISTED_NBT_TAG, persisted);
    }

    public static List<Entry> of(Player player) {
        return read(player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG));
    }
}
