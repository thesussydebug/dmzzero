package com.dmzzero.client;

import com.dmzzero.DMZZero;
import com.dmzzero.ZeroConfig;
import com.dmzzero.radar.BeepMath;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID, value = Dist.CLIENT)
public final class RadarBeep {
    public static final ResourceLocation SOUND = new ResourceLocation(DMZZero.MOD_ID, "radar_beep");
    private static final int STILL_DRAWN_TICKS = 5;
    private static final Set<BlockPos> FOUND = new HashSet<>();
    private static List<BlockPos> balls = List.of();
    private static int range;
    private static int sinceDrawn = STILL_DRAWN_TICKS;
    private static int sinceBeep = BeepMath.SLOWEST;

    private RadarBeep() {
    }

    public static void drawn(List<BlockPos> shown, int shownRange) {
        balls = List.copyOf(shown);
        range = shownRange;
        sinceDrawn = 0;
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.isPaused()) return;
        sinceBeep = Math.min(sinceBeep + 1, BeepMath.SLOWEST);
        if (sinceDrawn >= STILL_DRAWN_TICKS) return;
        sinceDrawn++;
        if (!ZeroConfig.CLIENT.radarBeep.get()) return;
        FOUND.retainAll(balls);
        int wait = BeepMath.ticksBetween(nearest(mc.player), range);
        if (wait == BeepMath.SILENT || sinceBeep < wait) return;
        sinceBeep = 0;
        mc.getSoundManager().play(new SimpleSoundInstance(SOUND, SoundSource.PLAYERS, ZeroConfig.CLIENT.radarBeepVolume.get().floatValue(), 1f,
                SoundInstance.createUnseededRandom(), false, 0, SoundInstance.Attenuation.NONE, 0, 0, 0, true));
    }

    private static double nearest(Player player) {
        double nearest = Double.POSITIVE_INFINITY;
        for (BlockPos ball : balls) {
            double dx = ball.getX() - player.getX(), dz = ball.getZ() - player.getZ();
            if (BeepMath.found(dx, ball.getY() - player.getY(), dz)) FOUND.add(ball);
            if (!FOUND.contains(ball)) nearest = Math.min(nearest, Math.sqrt(dx * dx + dz * dz));
        }
        return nearest;
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        FOUND.clear();
        balls = List.of();
        sinceDrawn = STILL_DRAWN_TICKS;
    }
}
