package com.dmzzero.client;

import com.dmzzero.DMZZero;
import com.dmzzero.network.ZeroNetwork;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;
import java.util.stream.Stream;

@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ZeroKeys {
    private ZeroKeys() {
    }

    public static List<KeyMapping> all() {
        return Stream.concat(Stream.of(ScouterClient.PING, BeamCancelKey.CANCEL, TechniqueSetKey.NEXT, BattleCryKey.OPEN),
                TrainingKey.keys().stream()).toList();
    }

    static void sendOnPress(KeyMapping key, String command) {
        Minecraft mc = Minecraft.getInstance();
        while (key.consumeClick()) {
            if (mc.player != null && mc.screen == null && mc.getConnection() != null
                    && ZeroNetwork.CHANNEL.isRemotePresent(mc.getConnection().getConnection())) {
                mc.player.connection.sendCommand(command);
            }
        }
    }

    @SubscribeEvent
    public static void onRegisterKeys(RegisterKeyMappingsEvent event) {
        for (KeyMapping key : all()) event.register(key);
    }
}
