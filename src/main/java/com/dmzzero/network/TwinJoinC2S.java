package com.dmzzero.network;

import com.dmzzero.twin.TwinCharge;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record TwinJoinC2S(int slot) {

    public static void encode(TwinJoinC2S msg, FriendlyByteBuf buf) {
        buf.writeByte(msg.slot);
    }

    public static TwinJoinC2S decode(FriendlyByteBuf buf) {
        return new TwinJoinC2S(buf.readByte());
    }

    public static void handle(TwinJoinC2S msg, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context c = ctx.get();
        c.enqueueWork(() -> {
            ServerPlayer sender = c.getSender();
            if (sender != null) TwinCharge.tap(sender, msg.slot);
        });
        c.setPacketHandled(true);
    }
}
