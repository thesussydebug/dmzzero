package com.dmzzero.client;

import com.dmzzero.DMZZero;
import com.dmzzero.ZeroConfig;
import com.dmzzero.network.ZeroNetwork;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID, value = Dist.CLIENT)
public final class MissingServerLine {
    private MissingServerLine() {
    }

    @SubscribeEvent
    public static void onLoggingIn(ClientPlayerNetworkEvent.LoggingIn event) {
        if (!ZeroConfig.CLIENT.missingServerLine.get() || ZeroNetwork.CHANNEL.isRemotePresent(event.getConnection())) return;
        event.getPlayer().displayClientMessage(Component.translatableWithFallback("message.dmzzero.server.missing",
                "DMZ Zero isn't present on this server, only client-side features are enabled!"), false);
    }
}
