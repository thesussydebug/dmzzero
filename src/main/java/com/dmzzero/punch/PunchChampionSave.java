package com.dmzzero.punch;

import com.dmzzero.punch.PunchChampionMath.Champion;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

// the server's Punch Machine champion, kept on the overworld (data/dmzzero_punch.dat)
public final class PunchChampionSave extends SavedData {
    private static final String NAME = "dmzzero_punch";
    private Champion champion;

    public static PunchChampionSave get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(PunchChampionSave::load, PunchChampionSave::new, NAME);
    }

    public static PunchChampionSave load(CompoundTag tag) {
        PunchChampionSave s = new PunchChampionSave();
        if (tag.hasUUID("player") && PunchChampionMath.valid(tag.getDouble("damage"))) {
            s.champion = new Champion(tag.getDouble("damage"), tag.getUUID("player"), PunchChampionMath.name(tag.getString("name")),
                    PunchChampionMath.technique(tag.getString("technique")), PunchChampionMath.type(tag.getString("type")));
        }
        return s;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        if (champion == null) return tag;
        tag.putDouble("damage", champion.damage());
        tag.putUUID("player", champion.player());
        tag.putString("name", champion.name());
        tag.putString("technique", champion.technique());
        tag.putString("type", champion.type());
        return tag;
    }

    public Champion champion() {
        return champion;
    }

    public void set(Champion champion) {
        if (champion == this.champion) return;
        this.champion = champion;
        setDirty();
    }
}
