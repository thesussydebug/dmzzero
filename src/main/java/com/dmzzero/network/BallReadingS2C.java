package com.dmzzero.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record BallReadingS2C(int holder, float share) {
    public static void encode(BallReadingS2C msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.holder);
        buf.writeFloat(msg.share);
    }

    public static BallReadingS2C decode(FriendlyByteBuf buf) {
        return new BallReadingS2C(buf.readVarInt(), buf.readFloat());
    }

    public static void handle(BallReadingS2C msg, Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.dmzzero.client.ScouterCharges.ball(msg.holder, msg.share));
        ctx.get().setPacketHandled(true);
    }
}
