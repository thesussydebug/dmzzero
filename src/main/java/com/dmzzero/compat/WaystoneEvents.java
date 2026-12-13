package com.dmzzero.compat;

import net.blay09.mods.balm.api.Balm;
import net.blay09.mods.waystones.api.WaystoneTeleportEvent;
import net.minecraft.server.level.ServerPlayer;

final class WaystoneEvents {
    private WaystoneEvents() {
    }

    static void listen() {
        Balm.getEvents().onEvent(WaystoneTeleportEvent.Post.class, WaystoneEvents::post);
    }

    private static void post(WaystoneTeleportEvent.Post event) {
        if (event.getContext().getEntity() instanceof ServerPlayer player) Waystones.paid(player);
    }
}
