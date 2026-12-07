package com.dmzzero.client;

import com.dmzzero.DMZZero;
import com.dmzzero.ZeroConfig;
import com.dmzzero.network.ClashReadingS2C;
import com.dmzzero.scouter.ScouterMath;
import com.dmzzero.scouter.Scouters;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;

@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID, value = Dist.CLIENT)
public final class ScouterClashes {
    private static final int READING_TICKS = 10;
    private static final double GLOW_PER_SIZE = 2.5;
    private static final double CLEAR_OF_GLOW = 0.5;
    private static final float MOST_SIZE = 20f;
    private static final int MOST = 8;
    private static final Map<Integer, Reading> SEEN = new HashMap<>();
    private static final Map<Integer, Boolean> FIRST_ON_RIGHT = new HashMap<>();
    private static int drawn;
    private static String lastText = "";

    private record Reading(Vec3 at, float size, String first, String second, float share, Vec3 firstAt, long time) {
    }

    private ScouterClashes() {
    }

    public static void received(ClashReadingS2C msg) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || !ScouterMath.finite(msg.x(), msg.y(), msg.z()) || !ScouterMath.finite(msg.firstX(), msg.firstY(), msg.firstZ())
                || !Float.isFinite(msg.share()) || !Float.isFinite(msg.size())) return;
        if (!SEEN.containsKey(msg.key()) && SEEN.size() >= MOST) return;
        SEEN.put(msg.key(), new Reading(new Vec3(msg.x(), msg.y(), msg.z()), Mth.clamp(msg.size(), 0f, MOST_SIZE), msg.first(), msg.second(),
                Mth.clamp(msg.share(), 0f, 1f), new Vec3(msg.firstX(), msg.firstY(), msg.firstZ()), mc.level.getGameTime()));
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || SEEN.isEmpty() || !ZeroConfig.CLIENT.clashLabels.get()) return;
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer me = mc.player;
        if (me == null || mc.level == null || mc.options.hideGui) return;
        long now = mc.level.getGameTime();
        SEEN.values().removeIf(r -> now - r.time > READING_TICKS);
        FIRST_ON_RIGHT.keySet().retainAll(SEEN.keySet());
        ScouterMath.Channel channel = Scouters.wearing(me);
        if (channel == null || SEEN.isEmpty()) return;
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        Vector3f left = event.getCamera().getLeftVector();
        for (Map.Entry<Integer, Reading> e : SEEN.entrySet()) {
            Reading r = e.getValue();
            Vec3 toFirst = r.firstAt.subtract(r.at);
            double across = toFirst.x * left.x() + toFirst.y * left.y() + toFirst.z * left.z();
            boolean onRight = ScouterMath.firstOnRight(across, toFirst.length(), FIRST_ON_RIGHT.getOrDefault(e.getKey(), false));
            FIRST_ON_RIGHT.put(e.getKey(), onRight);
            String text = ScouterMath.clash(r.first, r.share, r.second, onRight);
            Vec3 above = r.at.add(0, GLOW_PER_SIZE * r.size + CLEAR_OF_GLOW, 0);
            ScouterClient.label(event.getPoseStack(), event.getCamera(), buffers, above, text, 1, 255, channel.color);
            drawn++;
            lastText = text;
        }
        buffers.endBatch();
    }

    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        SEEN.clear();
        FIRST_ON_RIGHT.clear();
    }

    public static int drawn() {
        return drawn;
    }

    public static String lastText() {
        return lastText;
    }
}
