package com.dmzzero.client;

import com.dmzzero.DMZZero;
import com.dmzzero.compat.DmzUltra;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

import java.util.List;

// K asks the server for the time chamber training menu; the server decides whether you may train
@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID, value = Dist.CLIENT)
public final class TrainingKey {
    private static final List<KeyMapping> KEYS = DmzUltra.hasChamberTraining() ? List.of()
            : List.of(new KeyMapping("key.dmzzero.training", KeyConflictContext.IN_GAME,
                    InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_K, "key.categories.dmzzero"));

    private TrainingKey() {
    }

    public static List<KeyMapping> keys() {
        return KEYS;
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase == TickEvent.Phase.END) KEYS.forEach(key -> ZeroKeys.sendOnPress(key, "dmzzero training"));
    }
}
