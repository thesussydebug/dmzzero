package com.dmzzero.network;

import com.dmzzero.blast.KiBlastLaser;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record KiBlastLaserC2S(boolean laser) {

    public static void encode(KiBlastLaserC2S msg, FriendlyByteBuf buf) {
        buf.writeBoolean(msg.laser);
    }

    public static KiBlastLaserC2S decode(FriendlyByteBuf buf) {
        return new KiBlastLaserC2S(buf.readBoolean());
    }

    public static void handle(KiBlastLaserC2S msg, Supplier<NetworkEvent.Context> ctx) {
        ServerPlayer sender = ctx.get().getSender();
        if (sender != null) ctx.get().enqueueWork(() -> KiBlastLaser.want(sender, msg.laser));
        ctx.get().setPacketHandled(true);
    }
}
