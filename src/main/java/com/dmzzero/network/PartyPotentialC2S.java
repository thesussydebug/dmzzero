package com.dmzzero.network;

import com.dmzzero.potential.PartyPotential;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record PartyPotentialC2S() {

    public static void encode(PartyPotentialC2S msg, FriendlyByteBuf buf) {
    }

    public static PartyPotentialC2S decode(FriendlyByteBuf buf) {
        return new PartyPotentialC2S();
    }

    public static void handle(PartyPotentialC2S msg, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context c = ctx.get();
        c.enqueueWork(() -> {
            ServerPlayer sender = c.getSender();
            if (sender != null) PartyPotential.request(sender);
        });
        c.setPacketHandled(true);
    }
}
