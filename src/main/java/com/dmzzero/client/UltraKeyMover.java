package com.dmzzero.client;

import com.dmzzero.DMZZero;
import com.dmzzero.ZeroConfig;
import com.dmzzero.compat.DmzUltra;
import com.dmzzero.compat.UltraKeys;
import com.dmzzero.mixin.client.KeyMappingAccess;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.settings.KeyModifier;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import java.util.Arrays;
import java.util.List;

@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID, value = Dist.CLIENT)
public final class UltraKeyMover {
    static final InputConstants.Key FROM = key(GLFW.GLFW_KEY_K);
    static final List<InputConstants.Key> SPOTS = List.of(key(GLFW.GLFW_KEY_I), key(GLFW.GLFW_KEY_INSERT));
    private static boolean checked = !DmzUltra.installed();
    @Nullable
    private static Component notice;

    private UltraKeyMover() {
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (checked || event.phase != TickEvent.Phase.END) return;
        checked = true;
        notice = tidy(Minecraft.getInstance().options);
    }

    @SubscribeEvent
    public static void onLoggingIn(ClientPlayerNetworkEvent.LoggingIn event) {
        if (notice != null) event.getPlayer().displayClientMessage(notice, false);
        notice = null;
    }

    @Nullable
    static Component tidy(Options options) {
        UltraKeys choice = ZeroConfig.CLIENT.ultraKeys.get();
        List<KeyMapping> ultra = Arrays.stream(options.keyMappings).filter(UltraKeyMover::startsOnK).toList();
        if (choice == UltraKeys.LEAVE || ultra.isEmpty()) return null;
        InputConstants.Key spot = freeSpot(options.keyMappings, ultra);
        if (spot == null) {
            DMZZero.LOG.info("DMZ Ultra's keys stay on K: every key they could move to is taken");
            return null;
        }
        ultra.forEach(key -> ((KeyMappingAccess) key).dmzzero$defaultKey(spot));
        return choice == UltraKeys.MOVE ? move(options, ultra, spot) : null;
    }

    @Nullable
    private static Component move(Options options, List<KeyMapping> ultra, InputConstants.Key spot) {
        List<KeyMapping> onK = ultra.stream().filter(key -> key.getKey().equals(FROM) && key.getKeyModifier() == KeyModifier.NONE).toList();
        onK.forEach(key -> key.setKey(spot));
        KeyMapping.resetMapping();
        options.save();
        ZeroConfig.CLIENT.ultraKeys.set(UltraKeys.MOVED);
        ZeroConfig.CLIENT.ultraKeys.save();
        if (onK.isEmpty()) return null;
        DMZZero.LOG.info("Moved DMZ Ultra's keys from K to {}: {}", spot.getName(), onK.stream().map(KeyMapping::getName).toList());
        return Component.translatableWithFallback("message.dmzzero.keys.ultraMoved",
                        "DMZ Zero moved these DMZ Ultra keys from %s to %s: %s. You can change them in Options, Controls, Key Binds.",
                        FROM.getDisplayName(), spot.getDisplayName(),
                        ComponentUtils.formatList(onK, Component.literal(", "), key -> Component.translatable(key.getName())))
                .withStyle(ChatFormatting.YELLOW);
    }

    private static boolean startsOnK(KeyMapping key) {
        return key.getName().startsWith(DmzUltra.KEY_PREFIX) && key.getDefaultKey().equals(FROM) && key.getDefaultKeyModifier() == KeyModifier.NONE;
    }

    @Nullable
    private static InputConstants.Key freeSpot(KeyMapping[] all, List<KeyMapping> ultra) {
        return SPOTS.stream()
                .filter(spot -> Arrays.stream(all).noneMatch(key -> key.getKey().equals(spot) && !ultra.contains(key)))
                .findFirst().orElse(null);
    }

    private static InputConstants.Key key(int code) {
        return InputConstants.Type.KEYSYM.getOrCreate(code);
    }
}
