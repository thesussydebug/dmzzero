package com.dmzzero.network;

import com.dmzzero.DMZZero;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

public final class KiBlastChannel {
    private static final String PROTOCOL = "1";

    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(DMZZero.MOD_ID, "ki_blast"),
            () -> PROTOCOL,
            NetworkRegistry.acceptMissingOr(PROTOCOL),
            NetworkRegistry.acceptMissingOr(PROTOCOL));

    private KiBlastChannel() {
    }

    public static void register() {
        CHANNEL.messageBuilder(KiBlastLaserC2S.class, 0, NetworkDirection.PLAY_TO_SERVER)
                .encoder(KiBlastLaserC2S::encode)
                .decoder(KiBlastLaserC2S::decode)
                .consumerNetworkThread(KiBlastLaserC2S::handle)
                .add();
    }
}
