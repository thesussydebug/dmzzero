package com.dmzzero.moon;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class FakeMoonSave extends SavedData {
    private static final String NAME = "dmzzero_fake_moons";
    private final Map<UUID, UUID> moons = new HashMap<>();

    public static FakeMoonSave get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FakeMoonSave::load, FakeMoonSave::new, NAME);
    }

    private static FakeMoonSave load(CompoundTag tag) {
        FakeMoonSave s = new FakeMoonSave();
        for (Tag t : tag.getList("moons", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) t;
            if (c.hasUUID("summoner") && c.hasUUID("moon")) s.moons.put(c.getUUID("summoner"), c.getUUID("moon"));
        }
        return s;
    }

    public UUID put(UUID summoner, UUID moon) {
        UUID old = moons.put(summoner, moon);
        setDirty();
        return old;
    }

    public UUID current(UUID summoner) {
        return moons.get(summoner);
    }

    public boolean holds(UUID moon) {
        return moons.containsValue(moon);
    }

    public void remove(UUID summoner, UUID moon) {
        if (moons.remove(summoner, moon)) setDirty();
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag();
        moons.forEach((summoner, moon) -> {
            CompoundTag c = new CompoundTag();
            c.putUUID("summoner", summoner);
            c.putUUID("moon", moon);
            list.add(c);
        });
        tag.put("moons", list);
        return tag;
    }
}
