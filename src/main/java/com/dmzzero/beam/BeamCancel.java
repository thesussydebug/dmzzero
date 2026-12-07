package com.dmzzero.beam;

import com.dmzzero.DMZZero;
import com.dmzzero.ZeroConfig;
import com.dmzzero.charge.ChargeCancel;
import com.dragonminez.common.init.entities.ki.KiWaveEntity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID)
public final class BeamCancel {
    private static final double LEFT_BEAM_REACH = 96;
    private static final Map<UUID, Long> LAST = new HashMap<>();

    private BeamCancel() {
    }

    public static String request(ServerPlayer player) {
        if (!ZeroConfig.SERVER.beamCancel.get()) return "off";
        if (!player.isAlive() || player.isSpectator()) return "cannot";
        long now = player.server.getTickCount();
        Long lastUse = LAST.get(player.getUUID());
        if (!BeamCancelMath.ready(now, lastUse == null ? BeamCancelMath.NEVER_USED : lastUse)) return "cooldown";
        LAST.put(player.getUUID(), now);
        boolean charge = ChargeCancel.cancel(player);
        List<KiWaveEntity> mine = ownWaves(player);
        if (mine.isEmpty()) return charge ? "ok" : "none";
        for (KiWaveEntity w : mine) {
            int life = BeamCancelMath.lifeFor(w.tickCount, w.isFiring());
            if (life == BeamCancelMath.DROP) w.discard();
            else w.setMaxLife(life);
        }
        return "ok";
    }

    private static List<KiWaveEntity> ownWaves(ServerPlayer player) {
        UUID id = player.getUUID();
        return player.serverLevel().getEntitiesOfClass(KiWaveEntity.class, player.getBoundingBox().inflate(LEFT_BEAM_REACH),
                w -> w.isAlive() && id.equals(w.getOwnerUUID()));
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        LAST.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        LAST.clear();
    }

    public static void ready(UUID who) {
        LAST.remove(who);
    }
}
