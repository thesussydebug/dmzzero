package com.dmzzero.network;

import io.netty.handler.codec.DecoderException;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record HealShowS2C(long[] positions, int seconds) {
    public static final int MAX = 1024;
    public static final int MAX_SECONDS = 60;

    public static void encode(HealShowS2C msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.positions.length);
        for (long p : msg.positions) buf.writeLong(p);
        buf.writeVarInt(msg.seconds);
    }

    public static HealShowS2C decode(FriendlyByteBuf buf) {
        int n = buf.readVarInt();
        if (n < 0 || n > MAX) throw new DecoderException("too many blocks to outline: " + n);
        long[] positions = new long[n];
        for (int i = 0; i < n; i++) positions[i] = buf.readLong();
        return new HealShowS2C(positions, Math.max(0, Math.min(MAX_SECONDS, buf.readVarInt())));
    }

    public static void handle(HealShowS2C msg, Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.dmzzero.client.HealOutlines.show(msg.positions, msg.seconds));
        ctx.get().setPacketHandled(true);
    }
}
