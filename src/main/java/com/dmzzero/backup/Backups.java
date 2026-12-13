package com.dmzzero.backup;

import com.dmzzero.DMZZero;
import com.dmzzero.ZeroConfig;
import com.dmzzero.duel.Duels;
import com.dmzzero.mixin.StorageManagerAccess;
import com.dmzzero.status.TickCost;
import com.dragonminez.common.stats.StatsCapability;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.stats.StatsProvider;
import com.dragonminez.server.storage.StorageManager;
import net.minecraft.Util;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.io.IOException;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID)
public final class Backups {
    static final String NAME = "name", LEVEL = "level", DATA = "data";
    private static final LevelResource FOLDER = new LevelResource("dmzzero/backups");
    private static final int CHECK_TICKS = 100;
    private static final Map<UUID, Long> LAST = new HashMap<>();
    private static final int COST = TickCost.id("server.backups", LAST::size);

    private Backups() {
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !ZeroConfig.SERVER.backups.get()) return;
        MinecraftServer server = player.server;
        UUID id = player.getUUID();
        Path folder = folder(player);
        Util.ioPool().execute(() -> {
            long newest = newest(folder);
            server.execute(() -> {
                if (server.getPlayerList().getPlayer(id) != null) LAST.put(id, newest);
            });
        });
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        LAST.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        LAST.clear();
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.getServer().getTickCount() % CHECK_TICKS != 0 || !ZeroConfig.SERVER.backups.get()) return;
        long start = TickCost.start();
        long now = System.currentTimeMillis();
        for (ServerPlayer player : event.getServer().getPlayerList().getPlayers()) {
            Long last = LAST.get(player.getUUID());
            if (last != null && BackupMath.due(now, last, ZeroConfig.SERVER.backupMinutes.get())) take(player);
        }
        TickCost.add(COST, start);
    }

    public static boolean take(ServerPlayer player) {
        StatsData data = StatsProvider.get(StatsCapability.INSTANCE, player).orElse(null);
        if (data == null || !data.getStatus().isHasCreatedCharacter() || data.getStatus().isFused() || StorageManager.isLoadPending(player)) return false;
        long now = System.currentTimeMillis();
        CompoundTag backup = new CompoundTag();
        backup.putString(NAME, player.getGameProfile().getName());
        backup.putInt(LEVEL, data.getLevel());
        backup.put(DATA, data.save().copy());
        LAST.put(player.getUUID(), now);
        Path folder = folder(player);
        int keep = ZeroConfig.SERVER.backupKeep.get();
        Util.ioPool().execute(() -> {
            try {
                BackupFiles.write(folder, now, backup, keep);
            } catch (IOException e) {
                DMZZero.LOG.error("The character backup of {} couldn't be saved", player.getGameProfile().getName(), e);
            }
        });
        return true;
    }

    public static String restore(ServerPlayer player, CompoundTag backup) {
        String busy = busy(player);
        if (busy != null) return busy;
        if (!backup.contains(DATA)) return "unreadable";
        boolean copied = take(player);
        apply(player, backup.getCompound(DATA));
        return copied ? "restored" : "restoredNoCopy";
    }

    public static String busy(ServerPlayer player) {
        StatsData data = StatsProvider.get(StatsCapability.INSTANCE, player).orElse(null);
        if (data == null || StorageManager.isLoadPending(player)) return "loading";
        if (!player.isAlive()) return "dead";
        if (data.getStatus().isFused()) return "fused";
        if (Duels.inDuel(player) || Duels.elsewhere(player)) return "fighting";
        return null;
    }

    public static void apply(ServerPlayer player, CompoundTag character) {
        StorageManagerAccess.dmzzero$apply(player, character.copy());
        player.setHealth(Math.min(player.getHealth(), player.getMaxHealth()));
    }

    static Path folder(ServerPlayer player) {
        return BackupFiles.folder(player.server.getWorldPath(FOLDER), player.getUUID());
    }

    private static long newest(Path folder) {
        try {
            List<Long> times = BackupFiles.times(folder);
            return times.isEmpty() ? 0 : times.get(0);
        } catch (IOException e) {
            DMZZero.LOG.error("Character backups in {} couldn't be listed", folder, e);
            return 0;
        }
    }
}
