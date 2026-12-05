package com.dmzzero.network;

import com.dmzzero.callout.BattleCries;
import com.dmzzero.callout.BattleCryMath;
import io.netty.handler.codec.DecoderException;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

// the battle cries a player changed on their screen, all in one message. BattleCries.request checks every one
public record BattleCryC2S(List<BattleCryMath.Change> changes) {

    public static void encode(BattleCryC2S msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.changes.size());
        for (BattleCryMath.Change c : msg.changes) {
            buf.writeUtf(c.id(), BattleCryMath.MAX_ID);
            buf.writeUtf(c.cry(), BattleCryMath.MAX_LENGTH);
        }
    }

    public static BattleCryC2S decode(FriendlyByteBuf buf) {
        int n = buf.readVarInt();
        if (n < 0 || n > BattleCryMath.MAX_CRIES) throw new DecoderException("too many technique callouts: " + n);
        List<BattleCryMath.Change> changes = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            changes.add(new BattleCryMath.Change(buf.readUtf(BattleCryMath.MAX_ID), buf.readUtf(BattleCryMath.MAX_LENGTH)));
        }
        return new BattleCryC2S(changes);
    }

    public static void handle(BattleCryC2S msg, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context c = ctx.get();
        c.enqueueWork(() -> {
            ServerPlayer sender = c.getSender();
            if (sender != null) BattleCries.request(sender, msg.changes);
        });
        c.setPacketHandled(true);
    }
}
