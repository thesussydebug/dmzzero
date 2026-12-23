package com.dmzzero.network;

import com.dmzzero.twin.CombineCraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record CombineC2S(CombineCraft.Order order) {
    private static final int MAX_ID = 128;

    public static void encode(CombineC2S msg, FriendlyByteBuf buf) {
        buf.writeUtf(msg.order.name(), CombineCraft.MAX_NAME);
        buf.writeUtf(msg.order.first(), MAX_ID);
        buf.writeUtf(msg.order.second(), MAX_ID);
        buf.writeInt(msg.order.inside());
        buf.writeInt(msg.order.edge());
        buf.writeInt(msg.order.outline());
    }

    public static CombineC2S decode(FriendlyByteBuf buf) {
        return new CombineC2S(new CombineCraft.Order(buf.readUtf(CombineCraft.MAX_NAME), buf.readUtf(MAX_ID), buf.readUtf(MAX_ID),
                buf.readInt(), buf.readInt(), buf.readInt()));
    }

    public static void handle(CombineC2S msg, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context c = ctx.get();
        c.enqueueWork(() -> {
            ServerPlayer sender = c.getSender();
            if (sender != null) CombineCraft.request(sender, msg.order);
        });
        c.setPacketHandled(true);
    }
}
