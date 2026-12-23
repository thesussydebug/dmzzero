package com.dmzzero.network;

import com.dmzzero.DMZZero;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

public final class KiBlastChannel {
    private static final String PROTOCOL = "2";

    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(DMZZero.MOD_ID, "ki_blast"),
            () -> PROTOCOL,
            NetworkRegistry.acceptMissingOr(PROTOCOL),
            NetworkRegistry.acceptMissingOr(PROTOCOL));

    private KiBlastChannel() {
    }

    public static void register() {
        CHANNEL.messageBuilder(KiBlastShotC2S.class, 0, NetworkDirection.PLAY_TO_SERVER)
                .encoder(KiBlastShotC2S::encode)
                .decoder(KiBlastShotC2S::decode)
                .consumerNetworkThread(KiBlastShotC2S::handle)
                .add();
        CHANNEL.messageBuilder(KiBlastChargeC2S.class, 1, NetworkDirection.PLAY_TO_SERVER)
                .encoder(KiBlastChargeC2S::encode)
                .decoder(KiBlastChargeC2S::decode)
                .consumerNetworkThread(KiBlastChargeC2S::handle)
                .add();
        CHANNEL.messageBuilder(KiBlastTargetsC2S.class, 2, NetworkDirection.PLAY_TO_SERVER)
                .encoder(KiBlastTargetsC2S::encode)
                .decoder(KiBlastTargetsC2S::decode)
                .consumerNetworkThread(KiBlastTargetsC2S::handle)
                .add();
    }
}
