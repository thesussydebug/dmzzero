package com.dmzzero.network;

import com.dmzzero.technique.TechniqueSetMath;
import com.dmzzero.technique.TechniqueSets;
import io.netty.handler.codec.DecoderException;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record TechniqueSetC2S(TechniqueSets.Action action, String name, String to) {

    public static void encode(TechniqueSetC2S msg, FriendlyByteBuf buf) {
        buf.writeEnum(msg.action);
        buf.writeUtf(msg.name, TechniqueSetMath.MAX_NAME);
        buf.writeUtf(msg.to, TechniqueSetMath.MAX_NAME);
    }

    public static TechniqueSetC2S decode(FriendlyByteBuf buf) {
        int action = buf.readVarInt();
        TechniqueSets.Action[] actions = TechniqueSets.Action.values();
        if (action < 0 || action >= actions.length) throw new DecoderException("unknown technique set action: " + action);
        return new TechniqueSetC2S(actions[action], buf.readUtf(TechniqueSetMath.MAX_NAME), buf.readUtf(TechniqueSetMath.MAX_NAME));
    }

    public static void handle(TechniqueSetC2S msg, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context c = ctx.get();
        c.enqueueWork(() -> {
            ServerPlayer sender = c.getSender();
            if (sender != null) TechniqueSets.request(sender, msg.action, msg.name, msg.to);
        });
        c.setPacketHandled(true);
    }
}
