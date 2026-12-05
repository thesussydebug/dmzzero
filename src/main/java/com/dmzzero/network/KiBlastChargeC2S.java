package com.dmzzero.network;

import com.dmzzero.blast.KiBlastCharge;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record KiBlastChargeC2S(boolean start) {

    public static void encode(KiBlastChargeC2S msg, FriendlyByteBuf buf) {
        buf.writeBoolean(msg.start);
    }

    public static KiBlastChargeC2S decode(FriendlyByteBuf buf) {
        return new KiBlastChargeC2S(buf.readBoolean());
    }

    public static void handle(KiBlastChargeC2S msg, Supplier<NetworkEvent.Context> ctx) {
        ServerPlayer sender = ctx.get().getSender();
        if (sender != null) ctx.get().enqueueWork(() -> {
            if (msg.start) KiBlastCharge.start(sender);
            else KiBlastCharge.release(sender);
        });
        ctx.get().setPacketHandled(true);
    }
}
