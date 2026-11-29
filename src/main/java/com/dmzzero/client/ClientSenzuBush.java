package com.dmzzero.client;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;

import java.util.HashMap;
import java.util.Map;

// what the server last said about the senzu bush a player is looking at, for Jade's tooltip. it's asked again every second
// while the player keeps looking, and what's older than a few seconds isn't shown
public final class ClientSenzuBush {
    private static final int ASK_TICKS = 20;
    private static final int FRESH_TICKS = 100;
    private static final int MAX_ENTRIES = 16;
    private static final Map<Long, Info> INFO = new HashMap<>();
    private static final Map<Long, Long> ASKED = new HashMap<>();

    public record Info(boolean tracked, int hours, String owner, long at) {
    }

    private ClientSenzuBush() {
    }

    /** Whether it's time to ask the server about this bush again; asking is noted. */
    public static boolean due(BlockPos pos, long now) {
        if (ASKED.size() > MAX_ENTRIES) ASKED.clear();
        Long last = ASKED.get(pos.asLong());
        if (last != null && now >= last && now - last < ASK_TICKS) return false;
        ASKED.put(pos.asLong(), now);
        return true;
    }

    /** The server's latest word on this bush, or null when there's none yet or it has gone stale. */
    public static Info get(BlockPos pos, long now) {
        Info info = INFO.get(pos.asLong());
        return info != null && now >= info.at() && now - info.at() <= FRESH_TICKS ? info : null;
    }

    public static void set(BlockPos pos, boolean tracked, int hours, String owner) {
        if (Minecraft.getInstance().level == null) return;
        if (INFO.size() > MAX_ENTRIES) INFO.clear();
        INFO.put(pos.asLong(), new Info(tracked, hours, owner, Minecraft.getInstance().level.getGameTime()));
    }
}
