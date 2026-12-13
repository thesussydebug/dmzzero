package com.dmzzero.transfer;

import com.dmzzero.DMZZero;
import com.dmzzero.backup.Backups;
import com.dmzzero.callout.BattleCries;
import com.dmzzero.diet.Senzu;
import com.dmzzero.potential.PotentialEvents;
import com.dmzzero.potential.PotentialService;
import com.dmzzero.tail.Tails;
import com.dmzzero.technique.TechniqueSets;
import com.dragonminez.common.stats.StatsCapability;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.stats.StatsProvider;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraftforge.fml.ModList;

import java.nio.file.Path;

public final class Transfer {
    static final int FORMAT = 1;
    static final String FORMAT_KEY = "format", ZERO_VERSION = "dmzzero", DMZ_VERSION = "dragonminez", NAME = "name", ID = "id",
            TIME = "time", LEVEL = "level", CHARACTER = "character", ZERO = "zero";
    private static final String ROOT = "dmzzero";
    private static final LevelResource FOLDER = new LevelResource("dmzzero/exports");

    private Transfer() {
    }

    public static Path folder(MinecraftServer server) {
        return server.getWorldPath(FOLDER);
    }

    public static boolean hasCharacter(ServerPlayer player) {
        StatsData data = StatsProvider.get(StatsCapability.INSTANCE, player).orElse(null);
        return data != null && data.getStatus().isHasCreatedCharacter();
    }

    public static CompoundTag snapshot(ServerPlayer player) {
        StatsData data = StatsProvider.get(StatsCapability.INSTANCE, player).orElse(null);
        CompoundTag out = new CompoundTag();
        out.putInt(FORMAT_KEY, FORMAT);
        out.putString(ZERO_VERSION, DMZZero.version(ModList.get(), DMZZero.MOD_ID));
        out.putString(DMZ_VERSION, dmzVersion());
        out.putString(NAME, player.getGameProfile().getName());
        out.putUUID(ID, player.getUUID());
        out.putLong(TIME, System.currentTimeMillis());
        if (data != null && data.getStatus().isHasCreatedCharacter()) {
            out.putInt(LEVEL, data.getLevel());
            out.put(CHARACTER, data.save().copy());
        }
        out.put(ZERO, zero(player).copy());
        return out;
    }

    public static String dmzVersion() {
        return DMZZero.version(ModList.get(), "dragonminez");
    }

    public static String problem(CompoundTag file) {
        if (file == null || !file.contains(ZERO) || !file.contains(FORMAT_KEY)) return "unreadable";
        if (file.getInt(FORMAT_KEY) > FORMAT) return "newer";
        return null;
    }

    public static String load(ServerPlayer player, CompoundTag file) {
        String problem = problem(file);
        if (problem != null) return problem;
        String busy = Backups.busy(player);
        if (busy != null) return busy;
        if (file.contains(CHARACTER)) Backups.apply(player, file.getCompound(CHARACTER));
        putZero(player, ResetPart.arriving(file.getCompound(ZERO), zero(player)));
        refresh(player);
        return "loaded";
    }

    public static String reset(ServerPlayer player, ResetPart part) {
        String busy = Backups.busy(player);
        if (busy != null) return busy;
        putZero(player, part.reset(zero(player)));
        if (part == ResetPart.POTENTIAL || part == ResetPart.ALL) PotentialService.ensureRolled(player);
        refresh(player);
        return "reset";
    }

    static CompoundTag zero(ServerPlayer player) {
        return player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getCompound(ROOT);
    }

    private static void putZero(ServerPlayer player, CompoundTag zero) {
        CompoundTag persisted = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        persisted.put(ROOT, zero);
        player.getPersistentData().put(Player.PERSISTED_NBT_TAG, persisted);
    }

    private static void refresh(ServerPlayer player) {
        PotentialEvents.resetCarry(player.getUUID());
        PotentialService.sync(player);
        BattleCries.sync(player);
        TechniqueSets.sync(player);
        Senzu.refresh(player);
        Tails.refresh(player);
    }
}
