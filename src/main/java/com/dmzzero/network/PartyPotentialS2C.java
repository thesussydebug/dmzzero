package com.dmzzero.network;

import com.dmzzero.potential.PartyPotential;
import io.netty.handler.codec.DecoderException;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;

public record PartyPotentialS2C(Map<UUID, Integer> potentials) {

    public static void encode(PartyPotentialS2C msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.potentials.size());
        msg.potentials.forEach((id, potential) -> {
            buf.writeUUID(id);
            buf.writeVarInt(potential);
        });
    }

    public static PartyPotentialS2C decode(FriendlyByteBuf buf) {
        int n = buf.readVarInt();
        if (n < 0 || n > PartyPotential.MAX_MEMBERS) throw new DecoderException("too many party members: " + n);
        Map<UUID, Integer> potentials = new LinkedHashMap<>();
        for (int i = 0; i < n; i++) potentials.put(buf.readUUID(), buf.readVarInt());
        return new PartyPotentialS2C(potentials);
    }

    public static void handle(PartyPotentialS2C msg, Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.dmzzero.client.PartyPotentials.receive(msg.potentials));
        ctx.get().setPacketHandled(true);
    }
}
