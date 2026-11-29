package com.dmzzero.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

// the clothing pattern menu: the picks left, whether to open it, and what became of the last take. the client lists the
// patterns itself, since both sides have the same items
public record PatternMenuS2C(int picks, boolean open, Component news) {

    public static void encode(PatternMenuS2C msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.picks);
        buf.writeBoolean(msg.open);
        buf.writeComponent(msg.news);
    }

    public static PatternMenuS2C decode(FriendlyByteBuf buf) {
        return new PatternMenuS2C(buf.readVarInt(), buf.readBoolean(), buf.readComponent());
    }

    public static void handle(PatternMenuS2C msg, Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.dmzzero.client.PatternScreen.show(msg));
        ctx.get().setPacketHandled(true);
    }
}
