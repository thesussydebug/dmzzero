package com.dmzzero.network;

import com.dmzzero.pattern.PatternPicks;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

// Take in the clothing pattern menu. PatternPicks.request checks it
public record PatternPickC2S(ResourceLocation pattern) {

    public static void encode(PatternPickC2S msg, FriendlyByteBuf buf) {
        buf.writeResourceLocation(msg.pattern);
    }

    public static PatternPickC2S decode(FriendlyByteBuf buf) {
        return new PatternPickC2S(buf.readResourceLocation());
    }

    public static void handle(PatternPickC2S msg, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context c = ctx.get();
        c.enqueueWork(() -> {
            ServerPlayer sender = c.getSender();
            if (sender != null) PatternPicks.request(sender, msg.pattern);
        });
        c.setPacketHandled(true);
    }
}
