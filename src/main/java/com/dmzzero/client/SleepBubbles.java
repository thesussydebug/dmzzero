package com.dmzzero.client;

import com.dmzzero.DMZZero;
import com.dmzzero.ZeroConfig;
import com.dmzzero.sleep.BubbleMath;
import com.dmzzero.sleep.BubbleWatch;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.FastColor;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;

import java.util.HashMap;
import java.util.Map;

@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID, value = Dist.CLIENT)
public final class SleepBubbles {
    private static final double RANGE = 48;
    private static final double NOSE_ALONG = 0.2;
    private static final double NOSE_UP = 0.26;
    private static final int PARTS = 20;
    private static final int DROPS = 6;
    private static final double DROP_SPEED = 0.1;
    private static final float RIM = 0.88f;
    private static final int CENTER_COLOR = 0x30D8F0FF;
    private static final int EDGE_COLOR = 0x70A8D8F8;
    private static final int RIM_COLOR = 0xD0E8F8FF;
    private static final int SHINE_COLOR = 0xE0FFFFFF;
    private static final BubbleWatch<Integer, Vec3> WATCH = new BubbleWatch<>();
    private static int drawn;
    private static int popped;

    private SleepBubbles() {
    }

    @SubscribeEvent
    public static void onRender(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || !ZeroConfig.CLIENT.sleepBubble.get()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        Camera camera = event.getCamera();
        BufferBuilder buffer = null;
        for (Player p : mc.level.players()) {
            if (!asleep(p) || hidden(p, camera)) continue;
            Vec3 nose = nose(p, event.getPartialTick());
            if (nose.distanceToSqr(camera.getPosition()) > RANGE * RANGE) continue;
            if (!event.getFrustum().isVisible(AABB.ofSize(nose, 1, 1, 1))) continue;
            if (buffer == null) buffer = begin();
            float radius = BubbleMath.radius(p.tickCount + event.getPartialTick() + p.getId() * 17L);
            draw(buffer, event.getPoseStack(), camera, nose.add(0, radius, 0), radius);
        }
        if (buffer != null) end();
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent event) {
        ClientLevel level = Minecraft.getInstance().level;
        if (event.phase != TickEvent.Phase.END || level == null) return;
        if (!ZeroConfig.CLIENT.sleepBubble.get() || !ZeroConfig.CLIENT.sleepBubblePop.get()) {
            WATCH.clear();
            return;
        }
        Map<Integer, Vec3> now = new HashMap<>();
        for (Player p : level.players()) if (asleep(p)) now.put(p.getId(), nose(p, 1f).add(0, BubbleMath.SMALLEST, 0));
        WATCH.woken(now, id -> level.getEntity(id) instanceof Player).forEach(woken -> pop(level, woken.getKey(), woken.getValue()));
    }

    private static void pop(ClientLevel level, int id, Vec3 at) {
        Camera camera = Minecraft.getInstance().gameRenderer.getMainCamera();
        if (at.distanceToSqr(camera.getPosition()) > RANGE * RANGE) return;
        level.playLocalSound(at.x, at.y, at.z, SoundEvents.BUBBLE_COLUMN_BUBBLE_POP, SoundSource.PLAYERS, 0.8f, 1.2f, false);
        popped++;
        if (level.getEntity(id) instanceof Player p && hidden(p, camera)) return;
        level.addParticle(ParticleTypes.BUBBLE_POP, at.x, at.y, at.z, 0, 0, 0);
        for (int i = 0; i < DROPS; i++) {
            double angle = BubbleMath.angle(i, DROPS);
            level.addParticle(ParticleTypes.SPLASH, at.x, at.y, at.z, Math.cos(angle) * DROP_SPEED, DROP_SPEED, Math.sin(angle) * DROP_SPEED);
        }
    }

    @SubscribeEvent
    public static void onUnload(LevelEvent.Unload event) {
        if (event.getLevel().isClientSide()) WATCH.clear();
    }

    private static boolean asleep(Player p) {
        return p.isSleeping() && p.getBedOrientation() != null && !p.isInvisible();
    }

    private static boolean hidden(Player p, Camera camera) {
        return p == camera.getEntity() && !camera.isDetached();
    }

    private static Vec3 nose(Player p, float partialTick) {
        Direction head = p.getBedOrientation();
        return p.getPosition(partialTick).add(head.getStepX() * NOSE_ALONG, NOSE_UP, head.getStepZ() * NOSE_ALONG);
    }

    private static BufferBuilder begin() {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferBuilder buffer = Tesselator.getInstance().getBuilder();
        buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        return buffer;
    }

    private static void end() {
        Tesselator.getInstance().end();
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.disableBlend();
    }

    private static void draw(BufferBuilder buffer, PoseStack pose, Camera camera, Vec3 center, float radius) {
        Vec3 at = center.subtract(camera.getPosition());
        pose.pushPose();
        pose.translate(at.x, at.y, at.z);
        pose.mulPose(camera.rotation());
        Matrix4f m = pose.last().pose();
        ring(buffer, m, 0, 0, 0, radius * RIM, CENTER_COLOR, EDGE_COLOR);
        ring(buffer, m, 0, 0, radius * RIM, radius, RIM_COLOR, RIM_COLOR);
        ring(buffer, m, radius * 0.35f, radius * 0.4f, 0, radius * 0.18f, SHINE_COLOR, SHINE_COLOR);
        pose.popPose();
        drawn++;
    }

    private static void ring(BufferBuilder buffer, Matrix4f m, float x, float y, float inner, float outer, int innerColor, int outerColor) {
        for (int i = 0; i < PARTS; i++) {
            float c1 = (float) Math.cos(BubbleMath.angle(i, PARTS)), s1 = (float) Math.sin(BubbleMath.angle(i, PARTS));
            float c2 = (float) Math.cos(BubbleMath.angle(i + 1, PARTS)), s2 = (float) Math.sin(BubbleMath.angle(i + 1, PARTS));
            vertex(buffer, m, x + c1 * inner, y + s1 * inner, innerColor);
            vertex(buffer, m, x + c1 * outer, y + s1 * outer, outerColor);
            vertex(buffer, m, x + c2 * outer, y + s2 * outer, outerColor);
            vertex(buffer, m, x + c2 * inner, y + s2 * inner, innerColor);
        }
    }

    private static void vertex(BufferBuilder buffer, Matrix4f m, float x, float y, int color) {
        buffer.vertex(m, x, y, 0).color(FastColor.ARGB32.red(color), FastColor.ARGB32.green(color), FastColor.ARGB32.blue(color),
                FastColor.ARGB32.alpha(color)).endVertex();
    }

    public static int popped() {
        return popped;
    }

    public static int drawn() {
        return drawn;
    }
}
