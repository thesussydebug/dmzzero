package com.dmzzero.lift;

import net.minecraft.network.protocol.game.ClientboundSetPassengersPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.TickTask;
import net.minecraft.server.level.ServerPlayer;

// vanilla tells everyone watching the carrier, but not the carrier themself
public final class CarrierView {
    private CarrierView() {
    }

    public static void tell(ServerPlayer carrier) {
        if (carrier.connection != null) carrier.connection.send(new ClientboundSetPassengersPacket(carrier));
    }

    public static void tellAfterDismount(ServerPlayer carrier) {
        MinecraftServer server = carrier.server;
        server.tell(new TickTask(server.getTickCount(), () -> tell(carrier)));
    }
}
