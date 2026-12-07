package com.dmzzero.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record ClashReadingS2C(int key, double x, double y, double z, float size, String first, String second, float share,
                              double firstX, double firstY, double firstZ) {
    private static final int MAX_NAME = 64;

    public static void encode(ClashReadingS2C msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.key);
        buf.writeDouble(msg.x);
        buf.writeDouble(msg.y);
        buf.writeDouble(msg.z);
        buf.writeFloat(msg.size);
        buf.writeUtf(within(msg.first), MAX_NAME);
        buf.writeUtf(within(msg.second), MAX_NAME);
        buf.writeFloat(msg.share);
        buf.writeDouble(msg.firstX);
        buf.writeDouble(msg.firstY);
        buf.writeDouble(msg.firstZ);
    }

    private static String within(String name) {
        return name.length() > MAX_NAME ? name.substring(0, MAX_NAME) : name;
    }

    public static ClashReadingS2C decode(FriendlyByteBuf buf) {
        return new ClashReadingS2C(buf.readVarInt(), buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readFloat(), buf.readUtf(MAX_NAME),
                buf.readUtf(MAX_NAME), buf.readFloat(), buf.readDouble(), buf.readDouble(), buf.readDouble());
    }

    public static void handle(ClashReadingS2C msg, Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.dmzzero.client.ScouterClashes.received(msg));
        ctx.get().setPacketHandled(true);
    }
}
