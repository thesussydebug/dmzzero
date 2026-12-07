package com.dmzzero.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record ScouterPingS2C(int kind, int channel, String sender, String label, double x, double y, double z,
                             int entityId, double bp, double from) {
    public static final int PING = 0;
    public static final int SPIKE = 1;
    private static final int MAX_SENDER = 64;
    private static final int MAX_LABEL = 128;

    public static void encode(ScouterPingS2C msg, FriendlyByteBuf buf) {
        buf.writeByte(msg.kind);
        buf.writeByte(msg.channel);
        buf.writeUtf(msg.sender, MAX_SENDER);
        buf.writeUtf(labelWithinLimit(msg.label), MAX_LABEL);
        buf.writeDouble(msg.x);
        buf.writeDouble(msg.y);
        buf.writeDouble(msg.z);
        buf.writeVarInt(msg.entityId + 1);
        buf.writeDouble(msg.bp);
        buf.writeDouble(msg.from);
    }

    private static String labelWithinLimit(String label) {
        return label.length() > MAX_LABEL ? label.substring(0, MAX_LABEL) : label;
    }

    public static ScouterPingS2C decode(FriendlyByteBuf buf) {
        return new ScouterPingS2C(buf.readByte(), buf.readByte(), buf.readUtf(MAX_SENDER), buf.readUtf(MAX_LABEL), buf.readDouble(), buf.readDouble(),
                buf.readDouble(), buf.readVarInt() - 1, buf.readDouble(), buf.readDouble());
    }

    public static void handle(ScouterPingS2C msg, Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.dmzzero.client.ScouterClient.received(msg));
        ctx.get().setPacketHandled(true);
    }
}
