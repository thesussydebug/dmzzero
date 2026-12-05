package com.dmzzero.network;

import com.dmzzero.blast.BlastShot;
import com.dmzzero.blast.KiBlastShots;
import io.netty.handler.codec.DecoderException;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record KiBlastShotC2S(BlastShot shot) {

    public static void encode(KiBlastShotC2S msg, FriendlyByteBuf buf) {
        buf.writeEnum(msg.shot);
    }

    public static KiBlastShotC2S decode(FriendlyByteBuf buf) {
        int shot = buf.readVarInt();
        BlastShot[] shots = BlastShot.values();
        if (shot < 0 || shot >= shots.length) throw new DecoderException("unknown ki blast shot: " + shot);
        return new KiBlastShotC2S(shots[shot]);
    }

    public static void handle(KiBlastShotC2S msg, Supplier<NetworkEvent.Context> ctx) {
        ServerPlayer sender = ctx.get().getSender();
        if (sender != null) ctx.get().enqueueWork(() -> KiBlastShots.want(sender, msg.shot));
        ctx.get().setPacketHandled(true);
    }
}
