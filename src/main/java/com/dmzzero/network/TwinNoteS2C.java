package com.dmzzero.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record TwinNoteS2C(Component note) {
    public static void encode(TwinNoteS2C msg, FriendlyByteBuf buf) {
        buf.writeComponent(msg.note);
    }

    public static TwinNoteS2C decode(FriendlyByteBuf buf) {
        return new TwinNoteS2C(buf.readComponent());
    }

    public static void handle(TwinNoteS2C msg, Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.dmzzero.client.TwinHud.note(msg.note));
        ctx.get().setPacketHandled(true);
    }
}
