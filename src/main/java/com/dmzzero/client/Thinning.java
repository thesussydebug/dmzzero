package com.dmzzero.client;

import com.dmzzero.DMZZero;
import com.dmzzero.ZeroConfig;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID, value = Dist.CLIENT)
public final class Thinning {
    private static final int TICKS_A_SECOND = 20;
    private static final FrameRate RATE = new FrameRate();
    private static int ticks;

    private Thinning() {
    }

    public static boolean on() {
        return RATE.thin();
    }

    public static int half(int n) {
        return FrameRate.half(n, on());
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            RATE.reset();
            return;
        }
        if (++ticks % TICKS_A_SECOND != 0 || mc.isPaused()) return;
        boolean was = RATE.thin();
        boolean now = RATE.update(mc.getFps(), ZeroConfig.CLIENT.frameTarget.get());
        if (was != now) DMZZero.LOG.debug("DMZ Zero effects {} at {} fps", now ? "thinned" : "back to full", mc.getFps());
    }
}
