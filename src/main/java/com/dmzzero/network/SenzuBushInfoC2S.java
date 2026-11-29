package com.dmzzero.network;

import com.dmzzero.garden.SenzuBushInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

// Jade over a senzu bush: how long has it got, and whose is it
public record SenzuBushInfoC2S(BlockPos pos) {

    public static void encode(SenzuBushInfoC2S msg, FriendlyByteBuf buf) {
        buf.writeBlockPos(msg.pos);
    }

    public static SenzuBushInfoC2S decode(FriendlyByteBuf buf) {
        return new SenzuBushInfoC2S(buf.readBlockPos());
    }

    public static void handle(SenzuBushInfoC2S msg, Supplier<NetworkEvent.Context> ctx) {
        ServerPlayer sender = ctx.get().getSender();
        if (sender != null) {
            ctx.get().enqueueWork(() -> {
                SenzuBushInfo.Reply reply = SenzuBushInfo.answer(sender, msg.pos);
                if (reply != null) ZeroNetwork.send(sender, new SenzuBushInfoS2C(msg.pos, reply.tracked(), reply.hours(), reply.owner()));
            });
        }
        ctx.get().setPacketHandled(true);
    }
}
