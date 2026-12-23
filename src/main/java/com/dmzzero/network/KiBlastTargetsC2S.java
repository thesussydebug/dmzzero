package com.dmzzero.network;

import com.dmzzero.blast.KiBlastTargets;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record KiBlastTargetsC2S(boolean start) {

    public static void encode(KiBlastTargetsC2S msg, FriendlyByteBuf buf) {
        buf.writeBoolean(msg.start);
    }

    public static KiBlastTargetsC2S decode(FriendlyByteBuf buf) {
        return new KiBlastTargetsC2S(buf.readBoolean());
    }

    public static void handle(KiBlastTargetsC2S msg, Supplier<NetworkEvent.Context> ctx) {
        ServerPlayer sender = ctx.get().getSender();
        if (sender != null) ctx.get().enqueueWork(() -> {
            if (msg.start) KiBlastTargets.start(sender);
            else KiBlastTargets.release(sender);
        });
        ctx.get().setPacketHandled(true);
    }
}
