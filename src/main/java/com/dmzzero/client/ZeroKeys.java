package com.dmzzero.client;

import com.dmzzero.DMZZero;
import com.dmzzero.network.ZeroNetwork;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ZeroKeys {
    private static final Set<KeyMapping> HELD = new HashSet<>();

    private ZeroKeys() {
    }

    public static List<KeyMapping> all() {
        return Stream.concat(Stream.of(ScouterClient.PING, BeamCancelKey.CANCEL, TechniqueSetKey.NEXT, BattleCryKey.OPEN),
                TrainingKey.keys().stream()).toList();
    }

    static void sendOnPress(KeyMapping key, String command) {
        boolean clicked = false;
        while (key.consumeClick()) clicked = true;
        boolean fresh = clicked && !HELD.contains(key);
        if (key.isDown()) HELD.add(key);
        else HELD.remove(key);
        Minecraft mc = Minecraft.getInstance();
        if (fresh && mc.player != null && mc.screen == null && mc.getConnection() != null
                && ZeroNetwork.CHANNEL.isRemotePresent(mc.getConnection().getConnection())) {
            mc.player.connection.sendCommand(command);
        }
    }

    @SubscribeEvent
    public static void onRegisterKeys(RegisterKeyMappingsEvent event) {
        for (KeyMapping key : all()) event.register(key);
    }
}
