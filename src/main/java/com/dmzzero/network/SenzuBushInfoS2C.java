package com.dmzzero.network;

import com.dmzzero.garden.SenzuBushInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

// the answer to SenzuBushInfoC2S: hours is 0 once the bush is ripe
public record SenzuBushInfoS2C(BlockPos pos, boolean tracked, int hours, String owner) {

    public static void encode(SenzuBushInfoS2C msg, FriendlyByteBuf buf) {
        buf.writeBlockPos(msg.pos);
        buf.writeBoolean(msg.tracked);
        buf.writeVarInt(msg.hours);
        buf.writeUtf(msg.owner, SenzuBushInfo.MAX_NAME);
    }

    public static SenzuBushInfoS2C decode(FriendlyByteBuf buf) {
        return new SenzuBushInfoS2C(buf.readBlockPos(), buf.readBoolean(), buf.readVarInt(), buf.readUtf(SenzuBushInfo.MAX_NAME));
    }

    public static void handle(SenzuBushInfoS2C msg, Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.dmzzero.client.ClientSenzuBush.set(msg.pos, msg.tracked, msg.hours, msg.owner));
        ctx.get().setPacketHandled(true);
    }
}
