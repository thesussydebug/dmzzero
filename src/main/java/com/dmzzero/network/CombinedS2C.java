package com.dmzzero.network;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record CombinedS2C(String id, CompoundTag saved) {
    public static final CombinedS2C FORGET = new CombinedS2C("", new CompoundTag());

    public static void encode(CombinedS2C msg, FriendlyByteBuf buf) {
        buf.writeUtf(msg.id);
        buf.writeNbt(msg.saved);
    }

    public static CombinedS2C decode(FriendlyByteBuf buf) {
        return new CombinedS2C(buf.readUtf(), buf.readNbt());
    }

    public static void handle(CombinedS2C msg, Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.dmzzero.client.CombinedStats.learn(msg.id, msg.saved));
        ctx.get().setPacketHandled(true);
    }
}
