package com.dmzzero.compat.journeymap;

import com.dmzzero.ZeroConfig;
import journeymap.api.v2.client.entity.WrappedEntity;
import journeymap.api.v2.client.event.EntityRadarUpdateEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

import java.lang.ref.WeakReference;

final class ClientRadar {

    private ClientRadar() {
    }

    static void update(EntityRadarUpdateEvent event) {
        if (event.getType() != EntityRadarUpdateEvent.EntityType.PLAYER) return;
        WrappedEntity entry = event.getWrappedEntity();
        LocalPlayer me = Minecraft.getInstance().player;
        if (me == null || !(entity(entry) instanceof Player target)) return;
        if (ZeroConfig.read(ZeroConfig.SERVER.cloakMaps, false) && Radar.hides(target, me, ZeroConfig.read(ZeroConfig.SERVER.cloakMapsOps, false))) {
            entry.setDisable(true);
        }
    }

    private static Entity entity(WrappedEntity entry) {
        WeakReference<Entity> ref = entry.getEntityRef();
        return ref == null ? null : ref.get();
    }
}
