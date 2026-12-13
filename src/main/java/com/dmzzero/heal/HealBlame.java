package com.dmzzero.heal;

import com.mojang.authlib.GameProfile;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.GameProfileCache;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.Projectile;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class HealBlame {
    public static final int DEFAULT_RADIUS = 16;
    public static final int MAX_RADIUS = 64;
    private static final int NAMED_ONE_BY_ONE = 8;

    private HealBlame() {
    }

    public static UUID playerBehind(Entity source) {
        return doer(source) instanceof ServerPlayer player ? player.getUUID() : null;
    }

    public static Entity doer(Entity source) {
        return source instanceof Projectile shot ? shot.getOwner() : source;
    }

    static List<Component> lines(MinecraftServer server, HealQueue.Tally tally, int radius) {
        List<Component> out = new ArrayList<>();
        if (tally.total() == 0) {
            out.add(Component.translatableWithFallback("dmzzero.heal.who.none", "No damaged blocks within %s blocks of here are waiting to heal.", radius));
            return out;
        }
        out.add(Component.translatableWithFallback("dmzzero.heal.who.header", "%s damaged blocks within %s blocks of here are waiting to heal:",
                tally.total(), radius));
        List<Map.Entry<UUID, Integer>> ranked = HealMath.ranked(tally.byPlayer());
        int shown = Math.min(NAMED_ONE_BY_ONE, ranked.size());
        for (Map.Entry<UUID, Integer> e : ranked.subList(0, shown)) {
            out.add(Component.translatableWithFallback("dmzzero.heal.who.player", "%s: %s blocks", knownNameOrId(server, e.getKey()), e.getValue()));
        }
        if (ranked.size() > shown) {
            int rest = ranked.subList(shown, ranked.size()).stream().mapToInt(Map.Entry::getValue).sum();
            out.add(Component.translatableWithFallback("dmzzero.heal.who.more", "%s more players: %s blocks", ranked.size() - shown, rest));
        }
        if (tally.unknown() > 0) {
            out.add(Component.translatableWithFallback("dmzzero.heal.who.unknown",
                    "Not traced to a player: %s blocks (damage from before it was recorded, a mob or a boss)", tally.unknown()).withStyle(ChatFormatting.GRAY));
        }
        return out;
    }

    private static String knownNameOrId(MinecraftServer server, UUID id) {
        ServerPlayer online = server.getPlayerList().getPlayer(id);
        if (online != null) return online.getGameProfile().getName();
        GameProfileCache cache = server.getProfileCache();
        return cache == null ? id.toString() : cache.get(id).map(GameProfile::getName).orElse(id.toString());
    }
}
