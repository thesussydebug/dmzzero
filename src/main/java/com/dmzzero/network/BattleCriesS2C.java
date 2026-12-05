package com.dmzzero.network;

import com.dmzzero.callout.BattleCryMath;
import io.netty.handler.codec.DecoderException;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;

// a player's own battle cries by technique id, on login and after they change some
public record BattleCriesS2C(Map<String, String> cries) {

    public static void encode(BattleCriesS2C msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.cries.size());
        msg.cries.forEach((id, cry) -> {
            buf.writeUtf(id, BattleCryMath.MAX_ID);
            buf.writeUtf(cry, BattleCryMath.MAX_LENGTH);
        });
    }

    public static BattleCriesS2C decode(FriendlyByteBuf buf) {
        int n = buf.readVarInt();
        if (n < 0 || n > BattleCryMath.MAX_CRIES) throw new DecoderException("too many technique callouts: " + n);
        Map<String, String> cries = new LinkedHashMap<>();
        for (int i = 0; i < n; i++) cries.put(buf.readUtf(BattleCryMath.MAX_ID), buf.readUtf(BattleCryMath.MAX_LENGTH));
        return new BattleCriesS2C(cries);
    }

    public static void handle(BattleCriesS2C msg, Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.dmzzero.client.ClientBattleCries.receive(msg.cries));
        ctx.get().setPacketHandled(true);
    }
}
