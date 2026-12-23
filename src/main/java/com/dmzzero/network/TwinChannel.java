package com.dmzzero.network;

import com.dmzzero.DMZZero;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public final class TwinChannel {
    private static final String PROTOCOL = "3";

    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(DMZZero.MOD_ID, "twin_beam"),
            () -> PROTOCOL,
            NetworkRegistry.acceptMissingOr(PROTOCOL),
            NetworkRegistry.acceptMissingOr(PROTOCOL));

    private TwinChannel() {
    }

    public static void register() {
        CHANNEL.messageBuilder(TwinJoinC2S.class, 0, NetworkDirection.PLAY_TO_SERVER)
                .encoder(TwinJoinC2S::encode)
                .decoder(TwinJoinC2S::decode)
                .consumerNetworkThread(TwinJoinC2S::handle)
                .add();
        CHANNEL.messageBuilder(TwinChargeS2C.class, 1, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(TwinChargeS2C::encode)
                .decoder(TwinChargeS2C::decode)
                .consumerMainThread(TwinChargeS2C::handle)
                .add();
        CHANNEL.messageBuilder(CombineC2S.class, 2, NetworkDirection.PLAY_TO_SERVER)
                .encoder(CombineC2S::encode)
                .decoder(CombineC2S::decode)
                .consumerNetworkThread(CombineC2S::handle)
                .add();
        CHANNEL.messageBuilder(CombinedS2C.class, 3, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(CombinedS2C::encode)
                .decoder(CombinedS2C::decode)
                .consumerMainThread(CombinedS2C::handle)
                .add();
        CHANNEL.messageBuilder(TwinNoteS2C.class, 4, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(TwinNoteS2C::encode)
                .decoder(TwinNoteS2C::decode)
                .consumerMainThread(TwinNoteS2C::handle)
                .add();
    }

    public static void send(ServerPlayer player, Object message) {
        if (player instanceof FakePlayer || player.connection == null || !CHANNEL.isRemotePresent(player.connection.connection)) return;
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), message);
    }
}
