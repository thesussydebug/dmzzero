package com.dmzzero.charge;

import com.dmzzero.DMZZero;
import com.dmzzero.ZeroConfig;
import com.dmzzero.status.TickCost;
import com.dragonminez.common.network.StatsDeltaSync;
import com.dragonminez.common.stats.StatsCapability;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.stats.StatsProvider;
import com.dragonminez.common.stats.techniques.Techniques;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.UUID;

@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID)
public final class ChargeCancel {
    private static final ChargeTally PAID = new ChargeTally();
    private static final int COST = TickCost.id("beams.cancel", PAID::size);
    private static int cancelled;
    private static float lastRefund;

    private ChargeCancel() {
    }

    public static void paid(ServerPlayer player, StatsData data, int whole) {
        if (whole > 0 && data.getResources().getCurrentEnergy() >= whole) {
            PAID.add(player.getUUID(), data.getTechniques().getChargingTechniqueId(), whole);
        }
    }

    public static void bought(ServerPlayer player, StatsData data, float ki) {
        PAID.add(player.getUUID(), data.getTechniques().getChargingTechniqueId(), ki);
    }

    public static boolean cancel(ServerPlayer player) {
        StatsData data = StatsProvider.get(StatsCapability.INSTANCE, player).orElse(null);
        String id = data == null ? null : charging(data.getTechniques());
        if (id == null) return false;
        data.getTechniques().clearTechniqueCharge();
        float back = ChargeTally.back(PAID.take(player.getUUID(), id), ZeroConfig.SERVER.beamCancelRefund.get());
        if (back > 0f) data.getResources().setCurrentEnergy(data.getResources().getCurrentEnergy() + back);
        StatsDeltaSync.markDirty(player, StatsDeltaSync.TECHNIQUES);
        cancelled++;
        lastRefund = back;
        return true;
    }

    private static String charging(Techniques t) {
        String id = t.getChargingTechniqueId();
        if (id == null || id.isEmpty() || !(t.isTechniqueCharging() || t.isTechniqueChargeActive())) return null;
        return id;
    }

    private static String charging(MinecraftServer server, UUID who) {
        ServerPlayer p = server.getPlayerList().getPlayer(who);
        StatsData data = p == null ? null : StatsProvider.get(StatsCapability.INSTANCE, p).orElse(null);
        return data == null ? null : charging(data.getTechniques());
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || PAID.isEmpty()) return;
        long start = TickCost.start();
        PAID.keepCharging(who -> charging(event.getServer(), who));
        TickCost.add(COST, start);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        PAID.forget(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        PAID.clear();
    }

    public static int cancelled() {
        return cancelled;
    }

    public static float lastRefund() {
        return lastRefund;
    }

    public static int tracked() {
        return PAID.size();
    }
}
