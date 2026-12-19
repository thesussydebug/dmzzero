package com.dmzzero.client;

import com.dmzzero.DMZZero;
import com.dmzzero.compat.DmzUltra;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.settings.IKeyConflictContext;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

import java.util.List;

@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID, value = Dist.CLIENT)
public final class TrainingKey {
    private static final boolean ULTRA = DmzUltra.hasChamberTraining();
    private static final KeyMapping KEY = new KeyMapping("key.dmzzero.training",
            ULTRA ? new TrainingContext(KeyConflictContext.IN_GAME, true) : KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_K, "key.categories.dmzzero");
    private static boolean handedOver = !ULTRA;

    private TrainingKey() {
    }

    public static List<KeyMapping> keys() {
        return List.of(KEY);
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (!handedOver) handOver(Minecraft.getInstance());
        ZeroKeys.sendOnPress(KEY, "dmzzero training");
    }

    private static void handOver(Minecraft mc) {
        if (mc.options == null) return;
        handedOver = true;
        for (KeyMapping key : mc.options.keyMappings) {
            if (!DmzUltra.CHAMBER_KEY.equals(key.getName())) continue;
            IKeyConflictContext was = key.getKeyConflictContext();
            if (!(was instanceof TrainingContext)) key.setKeyConflictContext(new TrainingContext(was, false));
            return;
        }
        DMZZero.LOG.warn("DMZ Ultra's Time Chamber key ({}) wasn't found, so [world.timeChamber.training] withUltra = ZERO can't take K from it", DmzUltra.CHAMBER_KEY);
    }
}
