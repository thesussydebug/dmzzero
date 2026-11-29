package com.dmzzero.garden;

import com.dmzzero.DMZZero;
import com.dmzzero.ZeroConfig;
import com.dmzzero.ZeroRegistry;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

// what Jade shows over a senzu bush: how long it has to ripen and whose it is. Jade only asks the server for blocks that
// have a block entity, and the bush has none, so the compat asks through DMZ Zero's own channel
@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID)
public final class SenzuBushInfo {
    // Jade reaches 5 blocks, more when another mod extends it
    private static final double RANGE = 24;
    private static final int COOLDOWN_TICKS = 10;
    public static final int MAX_NAME = 32;
    private static final Map<UUID, Long> LAST_ASKED = new HashMap<>();

    /** hours is 0 once ripe. owner is "" when its name isn't in the server's profile cache. A bush nobody tracks isn't {@code tracked}. */
    public record Reply(boolean tracked, int hours, String owner) {
        static final Reply UNTRACKED = new Reply(false, 0, "");
    }

    private SenzuBushInfo() {
    }

    /** The answer to a player looking at a bush, or null when the question isn't to be answered (off, too far, too often). */
    public static Reply answer(ServerPlayer asker, BlockPos pos) {
        if (!ZeroConfig.SERVER.senzuGarden.get() || !asker.isAlive() || !(asker.level() instanceof ServerLevel level)) return null;
        if (asker.distanceToSqr(Vec3.atCenterOf(pos)) > RANGE * RANGE || !level.isLoaded(pos)) return null;
        long tick = asker.server.getTickCount();
        Long last = LAST_ASKED.get(asker.getUUID());
        if (last != null && tick - last < COOLDOWN_TICKS) return null;
        LAST_ASKED.put(asker.getUUID(), tick);
        SenzuSave.Bush bush = SenzuSave.get(level).find(pos.asLong());
        if (bush == null || !level.getBlockState(pos).is(ZeroRegistry.SENZU_BUSH.get())) return Reply.UNTRACKED;
        long hours = SenzuMath.hoursLeft(level.getGameTime(), bush.since(), SenzuGarden.ripen(bush));
        return new Reply(true, (int) Math.min(Integer.MAX_VALUE, hours), ownerName(asker.server, bush.owner()));
    }

    // the profile cache is in memory, and a name it hasn't got is left out, never looked up over the network
    private static String ownerName(MinecraftServer server, UUID owner) {
        ServerPlayer online = server.getPlayerList().getPlayer(owner);
        String name = online != null ? online.getGameProfile().getName() : server.getProfileCache().get(owner).map(GameProfile::getName).orElse("");
        return name.length() <= MAX_NAME ? name : name.substring(0, MAX_NAME);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        LAST_ASKED.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        LAST_ASKED.clear();
    }
}
