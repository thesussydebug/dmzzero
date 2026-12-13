package com.dmzzero.compat;

import com.dmzzero.DMZZero;
import com.dmzzero.ZeroConfig;
import com.dragonminez.common.network.StatsDeltaSync;
import com.dragonminez.common.stats.StatsCapability;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.stats.StatsProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID)
public final class Waystones {
    static final String MOD_ID = "waystones";
    private static final boolean INSTALLED = ModList.get().isLoaded(MOD_ID);
    private static final double MOVED = 2.0;
    private static final Map<UUID, Trip> PENDING = new HashMap<>();
    private static volatile boolean listening;
    private static volatile boolean broken;
    private static Boolean testOn;

    private record Trip(float cost, ResourceKey<Level> from, Vec3 at) {
    }

    private Waystones() {
    }

    public static void listen() {
        if (!INSTALLED || listening) return;
        try {
            WaystoneEvents.listen();
            listening = true;
        } catch (LinkageError | RuntimeException e) {
            broken = true;
            DMZZero.LOG.warn("[DMZ Zero] Waystones' teleport events didn't answer as expected, so trips cost XP as Waystones sets them", e);
        }
    }

    public static String state() {
        if (!INSTALLED) return "absent";
        if (broken) return "broken";
        if (!on()) return "off";
        return listening ? "on" : "notStarted";
    }

    public static void setTestOn(Boolean on) {
        testOn = on;
    }

    private static boolean on() {
        return !broken && (testOn != null ? testOn : ZeroConfig.read(ZeroConfig.SERVER.waystoneKi, false));
    }

    public static int priced(Entity entity, int levels) {
        if (!on() || levels <= 0 || !(entity instanceof Player player) || player.getAbilities().instabuild) return levels;
        StatsData data = StatsProvider.get(StatsCapability.INSTANCE, player).orElse(null);
        if (data == null || !data.getStatus().isHasCreatedCharacter()) return levels;
        float cost = WaystoneMath.kiCost(levels, data.getMaxEnergy(), ZeroConfig.read(ZeroConfig.SERVER.waystoneKiPerLevel, 0.1));
        if (cost <= 0f || data.getResources().getCurrentEnergy() < cost) return levels;
        if (player instanceof ServerPlayer server) PENDING.put(server.getUUID(), new Trip(cost, server.level().dimension(), server.position()));
        return 0;
    }

    public static float paid(ServerPlayer player) {
        Trip trip = PENDING.remove(player.getUUID());
        if (trip == null || player.level().dimension() == trip.from() && player.position().distanceTo(trip.at()) < MOVED) return 0f;
        StatsData data = StatsProvider.get(StatsCapability.INSTANCE, player).orElse(null);
        if (data == null) return 0f;
        float ki = data.getResources().getCurrentEnergy();
        float taken = Math.min(trip.cost(), ki);
        data.getResources().setCurrentEnergy(ki - taken);
        StatsDeltaSync.markDirty(player);
        player.displayClientMessage(Component.translatableWithFallback("message.dmzzero.waystone.ki", "The trip took %s ki.", Math.round(taken)), true);
        return taken;
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && !PENDING.isEmpty()) PENDING.clear();
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        PENDING.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        PENDING.clear();
        testOn = null;
    }
}
