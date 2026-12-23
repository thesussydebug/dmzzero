package com.dmzzero.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record TwinChargeS2C(int color, int percent) {
    public static final TwinChargeS2C GONE = new TwinChargeS2C(0, -1);

    public static void encode(TwinChargeS2C msg, FriendlyByteBuf buf) {
        buf.writeInt(msg.color);
        buf.writeVarInt(msg.percent);
    }

    public static TwinChargeS2C decode(FriendlyByteBuf buf) {
        return new TwinChargeS2C(buf.readInt(), buf.readVarInt());
    }

    public static void handle(TwinChargeS2C msg, Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.dmzzero.client.TwinHud.show(msg.color, msg.percent));
        ctx.get().setPacketHandled(true);
    }
}
