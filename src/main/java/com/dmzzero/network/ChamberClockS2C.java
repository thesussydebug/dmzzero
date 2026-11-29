package com.dmzzero.network;

import com.dmzzero.chamber.ClientChamber;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

// the ticks you have left in the time chamber, once a second while they're being counted
public record ChamberClockS2C(long left) {
    public static void encode(ChamberClockS2C msg, FriendlyByteBuf buf) {
        buf.writeVarLong(msg.left);
    }

    public static ChamberClockS2C decode(FriendlyByteBuf buf) {
        return new ChamberClockS2C(buf.readVarLong());
    }

    public static void handle(ChamberClockS2C msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> ClientChamber.setLeft(msg.left));
        ctx.get().setPacketHandled(true);
    }
}
