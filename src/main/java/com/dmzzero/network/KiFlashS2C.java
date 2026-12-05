package com.dmzzero.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record KiFlashS2C(double x, double y, double z, int level) {

    public static void encode(KiFlashS2C msg, FriendlyByteBuf buf) {
        buf.writeDouble(msg.x);
        buf.writeDouble(msg.y);
        buf.writeDouble(msg.z);
        buf.writeByte(msg.level);
    }

    public static KiFlashS2C decode(FriendlyByteBuf buf) {
        return new KiFlashS2C(buf.readDouble(), buf.readDouble(), buf.readDouble(), Math.max(0, Math.min(15, buf.readByte())));
    }

    public static void handle(KiFlashS2C msg, Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.dmzzero.light.AuraLightClient.flash(msg.x, msg.y, msg.z, msg.level));
        ctx.get().setPacketHandled(true);
    }
}
