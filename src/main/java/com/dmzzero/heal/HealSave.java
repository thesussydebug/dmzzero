package com.dmzzero.heal;

import net.minecraft.core.UUIDUtil;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;

import java.io.File;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class HealSave extends SavedData {
    private static final String NAME = "dmzzero_healing";
    private static final String PALETTE = "palette";
    private static final String POS = "pos";
    private static final String ORIGINAL = "original";
    private static final String LEFT = "left";
    private static final String DUE = "due";
    private static final String OWNERS = "owners";
    private static final String WHO = "who";
    private static final String BLOCK_NAME = "Name";
    private static final int MISSING_BLOCK = -1;
    private static final int UUID_INTS = 4;
    private final HealQueue queue = new HealQueue();
    private final SupportWaits waits = new SupportWaits();

    public static HealSave get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(HealSave::load, HealSave::new, NAME);
    }

    public HealQueue queue() {
        return queue;
    }

    SupportWaits waits() {
        return waits;
    }

    public static HealSave load(CompoundTag tag) {
        HealSave s = new HealSave();
        int[] ids = paletteStateIds(tag.getList(PALETTE, Tag.TAG_COMPOUND));
        long[] pos = tag.getLongArray(POS);
        int[] original = tag.getIntArray(ORIGINAL);
        int[] left = tag.getIntArray(LEFT);
        long[] due = tag.getLongArray(DUE);
        UUID[] owners = owners(tag.getList(OWNERS, Tag.TAG_INT_ARRAY));
        int[] who = tag.getIntArray(WHO);
        int n = Math.min(Math.min(pos.length, due.length), Math.min(original.length, left.length));
        for (int i = 0; i < n; i++) {
            int o = original[i], l = left[i];
            if (!knownState(ids, o) || !knownState(ids, l)) continue;
            int by = i < who.length ? who[i] : 0;
            s.queue.record(pos[i], ids[o], ids[l], due[i], by > 0 && by <= owners.length ? owners[by - 1] : null);
        }
        return s;
    }

    private static int[] paletteStateIds(ListTag palette) {
        int[] ids = new int[palette.size()];
        for (int i = 0; i < ids.length; i++) ids[i] = stateId(palette.getCompound(i));
        return ids;
    }

    private static int stateId(CompoundTag state) {
        ResourceLocation name = ResourceLocation.tryParse(state.getString(BLOCK_NAME));
        if (name == null || !BuiltInRegistries.BLOCK.containsKey(name)) return MISSING_BLOCK;
        return Block.getId(NbtUtils.readBlockState(BuiltInRegistries.BLOCK.asLookup(), state));
    }

    private static boolean knownState(int[] ids, int paletteIndex) {
        return paletteIndex >= 0 && paletteIndex < ids.length && ids[paletteIndex] >= 0;
    }

    private static UUID[] owners(ListTag ownerTags) {
        UUID[] owners = new UUID[ownerTags.size()];
        for (int i = 0; i < owners.length; i++) {
            int[] id = ownerTags.getIntArray(i);
            owners[i] = id.length == UUID_INTS ? UUIDUtil.uuidFromIntArray(id) : null;
        }
        return owners;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        return write(queue.all(), tag);
    }

    @Override
    public void save(File file) {
        if (!isDirty()) return;
        HealQueue.Snapshot copy = queue.snapshot();
        setDirty(false);
        HealWriter.write(file, () -> write(copy.sorted(), new CompoundTag()));
    }

    static CompoundTag write(List<HealQueue.Entry> all, CompoundTag tag) {
        ListTag palette = new ListTag();
        Map<Integer, Integer> index = new HashMap<>();
        ListTag ownerTags = new ListTag();
        Map<UUID, Integer> ownerIndex = new HashMap<>();
        long[] pos = new long[all.size()];
        int[] original = new int[all.size()];
        int[] left = new int[all.size()];
        long[] due = new long[all.size()];
        int[] who = new int[all.size()];
        for (int i = 0; i < all.size(); i++) {
            HealQueue.Entry e = all.get(i);
            pos[i] = e.pos();
            original[i] = slot(e.original(), index, palette);
            left[i] = slot(e.left(), index, palette);
            due[i] = e.due();
            if (e.by() != null) {
                who[i] = ownerIndex.computeIfAbsent(e.by(), id -> {
                    ownerTags.add(NbtUtils.createUUID(id));
                    return ownerTags.size();
                });
            }
        }
        tag.put(PALETTE, palette);
        tag.putLongArray(POS, pos);
        tag.putIntArray(ORIGINAL, original);
        tag.putIntArray(LEFT, left);
        tag.putLongArray(DUE, due);
        tag.put(OWNERS, ownerTags);
        tag.putIntArray(WHO, who);
        return tag;
    }

    private static int slot(int stateId, Map<Integer, Integer> index, ListTag palette) {
        return index.computeIfAbsent(stateId, id -> {
            BlockState state = Block.stateById(id);
            palette.add(NbtUtils.writeBlockState(state));
            return palette.size() - 1;
        });
    }
}
