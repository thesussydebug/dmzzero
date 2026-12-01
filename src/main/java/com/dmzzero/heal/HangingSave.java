package com.dmzzero.heal;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.storage.LevelResource;

import java.io.File;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.UnaryOperator;

public final class HangingSave extends SavedData {
    private static final String NAME = "dmzzero_hangings";
    private final List<Hung> waiting = new ArrayList<>();

    public record Hung(CompoundTag entity, BlockPos at, long[] walls, long due, boolean rehang, UUID id) {
        public Hung(CompoundTag entity, BlockPos at, long[] walls, long due, boolean rehang) {
            this(entity, at, walls, due, rehang, entity.hasUUID("UUID") ? entity.getUUID("UUID") : null);
        }

        Hung dueAt(long when) {
            return new Hung(entity, at, walls, when, rehang, id);
        }

        Hung givenBack(long when) {
            return new Hung(entity, at, walls, when, false, id);
        }
    }

    public static HangingSave get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(HangingSave::load, HangingSave::new, NAME);
    }

    public static HangingSave load(CompoundTag tag) {
        HangingSave s = new HangingSave();
        for (Tag t : tag.getList("hung", Tag.TAG_COMPOUND)) {
            CompoundTag h = (CompoundTag) t;
            s.waiting.add(new Hung(h.getCompound("entity"), BlockPos.of(h.getLong("at")), h.getLongArray("walls"),
                    h.getLong("due"), h.getBoolean("rehang")));
        }
        return s;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        return write(waiting, tag);
    }

    @Override
    public void save(File file) {
        if (!isDirty()) return;
        List<Hung> copy = waiting();
        setDirty(false);
        HealWriter.write(file, () -> write(copy, new CompoundTag()));
    }

    void saveNow(ServerLevel level) {
        Path dimension = DimensionType.getStorageFolder(level.dimension(), level.getServer().getWorldPath(LevelResource.ROOT));
        save(dimension.resolve("data").resolve(NAME + ".dat").toFile());
    }

    private static CompoundTag write(List<Hung> all, CompoundTag tag) {
        ListTag list = new ListTag();
        for (Hung hung : all) {
            CompoundTag h = new CompoundTag();
            h.put("entity", hung.entity().copy());
            h.putLong("at", hung.at().asLong());
            h.putLongArray("walls", hung.walls());
            h.putLong("due", hung.due());
            h.putBoolean("rehang", hung.rehang());
            list.add(h);
        }
        tag.put("hung", list);
        return tag;
    }

    public int size() {
        return waiting.size();
    }

    public List<Hung> waiting() {
        return List.copyOf(waiting);
    }

    public void add(Hung hung) {
        waiting.add(hung);
        setDirty();
    }

    public boolean remove(Hung hung) {
        boolean removed = waiting.removeIf(h -> h == hung);
        if (removed) setDirty();
        return removed;
    }

    void postpone(Hung hung, long due) {
        if (waiting.removeIf(h -> h == hung)) waiting.add(hung.dueAt(due));
    }

    public void forget(UUID entity) {
        if (waiting.removeIf(h -> entity.equals(h.id()))) setDirty();
    }

    public void hurry(long now) {
        each(hung -> hung.dueAt(Math.min(hung.due(), now)));
    }

    public void giveBack(long now) {
        each(hung -> hung.givenBack(now));
    }

    private void each(UnaryOperator<Hung> change) {
        if (waiting.isEmpty()) return;
        waiting.replaceAll(change);
        setDirty();
    }
}
