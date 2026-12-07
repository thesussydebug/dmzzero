package com.dmzzero.charge;

import com.dmzzero.DMZZero;
import com.dmzzero.ZeroConfig;
import com.dmzzero.network.KiOverchargeS2C;
import com.dmzzero.network.ZeroNetwork;
import com.dmzzero.status.TickCost;
import com.dragonminez.common.network.StatsDeltaSync;
import com.dragonminez.common.stats.StatsCapability;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.stats.StatsProvider;
import com.dragonminez.common.stats.character.Status;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID)
public final class KiOvercharge {
    public static final String SKILL = "kiboost";
    private static final int COST = TickCost.id("ki.overcharge", () -> KiOvercharge.FADING.size() + KiOvercharge.CHARGED.size());
    private static final int EVERY = 4;
    private static final Map<UUID, Fade> FADING = new ConcurrentHashMap<>();
    private static final Map<UUID, Float> CHARGED = new ConcurrentHashMap<>();
    private static final Map<UUID, Float> SENT = new ConcurrentHashMap<>();
    private static StatsData raw;

    private record Fade(StatsData data, float ceiling) {
    }

    private KiOvercharge() {
    }

    public static boolean overcharging(Status status) {
        return status != null && (status.isKiBurstArmed() || status.isSurgeActive());
    }

    public static double extraPercent(StatsData data) {
        if (!ZeroConfig.SERVER.overcharge.get()) return 0.0;
        return OverchargeMath.extraPercent(data.getSkills().getSkillLevel(SKILL), ZeroConfig.SERVER.overchargePerLevel.get(),
                ZeroConfig.SERVER.overchargeMax.get());
    }

    public static float capacity(StatsData data, float max) {
        if (data == null || data == raw) return max;
        Player player = data.getPlayer();
        if (player == null || player.level().isClientSide()) return max;
        if (overcharging(data.getStatus())) return OverchargeMath.capacity(max, extraPercent(data), true);
        if (FADING.isEmpty()) return max;
        Fade f = FADING.get(player.getUUID());
        return f != null && f.data() == data && f.ceiling() > max ? f.ceiling() : max;
    }

    public static float fillPast(ServerPlayer player, StatsData data, float wanted) {
        float normal = normalMax(data);
        float next = Math.min(wanted, OverchargeMath.capacity(normal, extraPercent(data), true));
        if (next > normal) {
            Fade f = FADING.get(player.getUUID());
            float ceiling = f != null && f.data() == data ? Math.max(f.ceiling(), next) : next;
            FADING.put(player.getUUID(), new Fade(data, ceiling));
        }
        data.getResources().setCurrentEnergy(next);
        return data.getResources().getCurrentEnergy();
    }

    public static float normalMax(StatsData data) {
        StatsData before = raw;
        raw = data;
        try {
            return data.getMaxEnergy();
        } finally {
            raw = before;
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player) || player.tickCount % EVERY != 0) return;
        long start = TickCost.start();
        step(player);
        TickCost.add(COST, start);
    }

    public static void step(ServerPlayer player) {
        StatsData data = StatsProvider.get(StatsCapability.INSTANCE, player).orElse(null);
        UUID id = player.getUUID();
        if (data == null) return;
        float normal = normalMax(data);
        float current = data.getResources().getCurrentEnergy();
        if (overcharging(data.getStatus())) {
            float cap = data.getMaxEnergy();
            if (cap > normal) FADING.put(id, new Fade(data, cap));
            Float last = CHARGED.get(id);
            if (data.getStatus().isChargingKi() && cap > normal) {
                if (last != null) {
                    float perTick = OverchargeMath.fillPerTick(normal, extraPercent(data), ZeroConfig.SERVER.overchargeFillSeconds.get());
                    float next = OverchargeMath.topUp(last, current, cap, perTick, EVERY);
                    if (next > current) {
                        data.getResources().setCurrentEnergy(next);
                        StatsDeltaSync.markDirty(player);
                        current = data.getResources().getCurrentEnergy();
                    }
                }
                CHARGED.put(id, current);
            } else {
                CHARGED.remove(id);
            }
            tellHud(player, current, normal);
            return;
        }
        CHARGED.remove(id);
        Fade f = FADING.get(id);
        float ceiling = f != null && f.data() == data ? f.ceiling() : current;
        if (!(ceiling > normal) && !(current > normal)) {
            FADING.remove(id);
            tellHud(player, current, normal);
            return;
        }
        double share = Math.max(extraPercent(data), (ceiling - normal) / normal * 100.0);
        float perTick = OverchargeMath.fadePerTick(normal, share, ZeroConfig.SERVER.overchargeFadeSeconds.get());
        float next = OverchargeMath.fade(ceiling, current, normal, perTick >= Float.MAX_VALUE / EVERY ? Float.MAX_VALUE : perTick * EVERY);
        if (next > normal) FADING.put(id, new Fade(data, next));
        else FADING.remove(id);
        if (current > next) {
            data.getResources().setCurrentEnergy(next);
            StatsDeltaSync.markDirty(player);
            current = data.getResources().getCurrentEnergy();
        }
        tellHud(player, current, normal);
    }

    private static void tellHud(ServerPlayer player, float current, float normal) {
        UUID id = player.getUUID();
        Float sent = SENT.get(id);
        if (current > normal) {
            if (sent == null || OverchargeMath.worthSending(sent, current, normal)) {
                ZeroNetwork.send(player, new KiOverchargeS2C(current, normal));
                SENT.put(id, current);
            }
        } else if (sent != null) {
            ZeroNetwork.send(player, new KiOverchargeS2C(0f, normal));
            SENT.remove(id);
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        UUID id = event.getEntity().getUUID();
        FADING.remove(id);
        CHARGED.remove(id);
        SENT.remove(id);
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        FADING.clear();
        CHARGED.clear();
        SENT.clear();
    }

    public static void forget(ServerPlayer player) {
        FADING.remove(player.getUUID());
        CHARGED.remove(player.getUUID());
        SENT.remove(player.getUUID());
    }
}
