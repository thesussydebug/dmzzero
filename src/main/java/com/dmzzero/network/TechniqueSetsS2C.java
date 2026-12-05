package com.dmzzero.network;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record TechniqueSetsS2C(CompoundTag sets, Component news) {

    public static void encode(TechniqueSetsS2C msg, FriendlyByteBuf buf) {
        buf.writeNbt(msg.sets);
        buf.writeComponent(msg.news);
    }

    public static TechniqueSetsS2C decode(FriendlyByteBuf buf) {
        CompoundTag sets = buf.readNbt();
        return new TechniqueSetsS2C(sets == null ? new CompoundTag() : sets, buf.readComponent());
    }

    public static void handle(TechniqueSetsS2C msg, Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.dmzzero.client.ClientTechniqueSets.receive(msg.sets, msg.news));
        ctx.get().setPacketHandled(true);
    }
}
