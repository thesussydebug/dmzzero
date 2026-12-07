package com.dmzzero.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record FightMusicS2C(boolean fighting) {
    public static void encode(FightMusicS2C msg, FriendlyByteBuf buf) {
        buf.writeBoolean(msg.fighting);
    }

    public static FightMusicS2C decode(FriendlyByteBuf buf) {
        return new FightMusicS2C(buf.readBoolean());
    }

    public static void handle(FightMusicS2C msg, Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.dmzzero.client.FightMusic.fighting(msg.fighting));
        ctx.get().setPacketHandled(true);
    }
}
