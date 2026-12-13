package com.dmzzero.network;

import com.dmzzero.moon.MoonSpot;
import com.dmzzero.moon.MoonState;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record MoonSpotS2C(boolean known, float x, float y, float z, float radius) {

    public static MoonSpotS2C of(MoonSpot spot) {
        if (spot == null) return new MoonSpotS2C(false, 0, 0, 0, 0);
        return new MoonSpotS2C(true, (float) spot.direction().x(), (float) spot.direction().y(), (float) spot.direction().z(), (float) spot.radius());
    }

    public static void encode(MoonSpotS2C msg, FriendlyByteBuf buf) {
        buf.writeBoolean(msg.known);
        buf.writeFloat(msg.x);
        buf.writeFloat(msg.y);
        buf.writeFloat(msg.z);
        buf.writeFloat(msg.radius);
    }

    public static MoonSpotS2C decode(FriendlyByteBuf buf) {
        return new MoonSpotS2C(buf.readBoolean(), buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readFloat());
    }

    public static void handle(MoonSpotS2C msg, Supplier<NetworkEvent.Context> ctx) {
        MoonState.setClientSpot(msg.known ? MoonSpot.at(msg.x, msg.y, msg.z, msg.radius) : null);
        ctx.get().setPacketHandled(true);
    }
}
