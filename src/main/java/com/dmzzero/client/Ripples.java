package com.dmzzero.client;

import com.dmzzero.DMZZero;
import com.dmzzero.ZeroConfig;
import com.dmzzero.impact.RippleMath;
import com.dmzzero.sense.PowerSense;
import com.dragonminez.common.stats.StatsCapability;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.stats.StatsProvider;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

// charging ki over water sends rings across it, from right under the fighter and tinted by their aura. only on this screen
@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID, value = Dist.CLIENT)
public final class Ripples {
    private static final double RANGE = 64;
    private static final int MAX_RINGS = 32;
    private static final List<Ring> RINGS = new ArrayList<>();
    // by player id, the ticks until they send their next ring
    private static final Map<Integer, Integer> NEXT = new HashMap<>();
    private static int sent;

    private Ripples() {
    }

    private static final class Ring {
        final double x, y, z;
        final float strength, red, green, blue;
        final boolean hover;
        // which parts of the circle are over open water, looked up once a tick
        final boolean[] wet = new boolean[RippleMath.SEGMENTS];
        int age;

        Ring(double x, double y, double z, float strength, int rgb, boolean hover) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.strength = strength;
            this.hover = hover;
            this.red = (rgb >> 16 & 0xFF) / 255f;
            this.green = (rgb >> 8 & 0xFF) / 255f;
            this.blue = (rgb & 0xFF) / 255f;
        }
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || mc.isPaused()) return;
        if (!ZeroConfig.CLIENT.waterRipples.get()) {
            RINGS.clear();
            return;
        }
        RINGS.removeIf(r -> ++r.age >= RippleMath.LIFE);
        for (Ring r : RINGS) look(mc.level, r);
        NEXT.keySet().removeIf(id -> mc.level.getEntity(id) == null);
        for (Player p : mc.level.players()) {
            if (p.distanceToSqr(mc.player) > RANGE * RANGE) continue;
            StatsData d = p.isSpectator() ? null : StatsProvider.get(StatsCapability.INSTANCE, p).orElse(null);
            boolean charging = d != null && charging(d);
            int period = charging ? RippleMath.PERIOD : d != null && hovering(p, d) ? RippleMath.HOVER_PERIOD : 0;
            int wait = RippleMath.waitLeft(NEXT.getOrDefault(p.getId(), 0), period);
            if (period > 0 && wait == 0) {
                send(mc.level, p, d, charging);
                wait = period;
            }
            if (wait > 0) NEXT.put(p.getId(), wait);
            else NEXT.remove(p.getId());
        }
    }

    private static boolean charging(StatsData d) {
        return d.getStatus().isChargingKi() && !d.getStatus().isDescending() || d.getStatus().isActionCharging();
    }

    private static boolean hovering(Player p, StatsData d) {
        if (!ZeroConfig.CLIENT.hoverRipples.get() || p.onGround() || p.isInWater() || p.isPassenger()) return false;
        return RippleMath.hovering(d.getSkills().isSkillActive("fly"), Math.hypot(p.getX() - p.xo, p.getZ() - p.zo));
    }

    private static void send(ClientLevel level, Player p, StatsData d, boolean charging) {
        double surface = surface(level, p);
        if (Double.isNaN(surface)) return;
        double height = p.getY() - surface;
        float strength = charging ? RippleMath.strength(height) : RippleMath.hoverStrength(height);
        if (strength <= 0f) return;
        if (RINGS.size() >= MAX_RINGS && !makeRoom(charging)) return;
        Ring ring = new Ring(p.getX(), surface, p.getZ(), strength, RippleMath.tint(PowerSense.color(d.getCharacter().getActiveAuraColor())), !charging);
        look(level, ring);
        RINGS.add(ring);
        sent++;
    }

    private static boolean makeRoom(boolean charging) {
        if (!charging) return false;
        for (int i = 0; i < RINGS.size(); i++) {
            if (RINGS.get(i).hover) {
                RINGS.remove(i);
                return true;
            }
        }
        RINGS.remove(0);
        return true;
    }

    // the water's surface under a fighter's eyes, NaN with none in reach or something solid in between
    private static double surface(ClientLevel level, Player p) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(Mth.floor(p.getX()), Mth.floor(p.getEyeY()), Mth.floor(p.getZ()));
        // eyes under water: there's no surface to ring
        if (level.getFluidState(pos).is(FluidTags.WATER)) return Double.NaN;
        int depth = Mth.ceil(RippleMath.MAX_HEIGHT + p.getEyeHeight()) + 1;
        for (int i = 0; i < depth; i++, pos.move(0, -1, 0)) {
            FluidState fluid = level.getFluidState(pos);
            if (fluid.is(FluidTags.WATER)) return pos.getY() + fluid.getOwnHeight();
            if (level.getBlockState(pos).blocksMotion()) return Double.NaN;
        }
        return Double.NaN;
    }

    private static void look(ClientLevel level, Ring r) {
        float radius = RippleMath.radius(r.age + 1);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int y = Mth.ceil(r.y) - 1;
        for (int i = 0; i < r.wet.length; i++) {
            double a = RippleMath.angle(i + 0.5);
            pos.set(Mth.floor(r.x + Math.cos(a) * radius), y, Mth.floor(r.z + Math.sin(a) * radius));
            boolean water = level.getFluidState(pos).is(FluidTags.WATER);
            pos.move(0, 1, 0);
            r.wet[i] = water && !level.getFluidState(pos).is(FluidTags.WATER) && !level.getBlockState(pos).blocksMotion();
        }
    }

    @SubscribeEvent
    public static void onRender(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || RINGS.isEmpty()) return;
        Vec3 cam = event.getCamera().getPosition();
        PoseStack pose = event.getPoseStack();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        // far off, the lift alone is too little for the depth buffer to tell the ring from the water
        RenderSystem.polygonOffset(-1f, -10f);
        RenderSystem.enablePolygonOffset();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferBuilder buffer = Tesselator.getInstance().getBuilder();
        buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        for (Ring r : RINGS) {
            pose.pushPose();
            pose.translate(r.x - cam.x, r.y + RippleMath.LIFT - cam.y, r.z - cam.z);
            draw(buffer, pose.last().pose(), r, r.age + event.getPartialTick());
            pose.popPose();
        }
        Tesselator.getInstance().end();
        RenderSystem.polygonOffset(0f, 0f);
        RenderSystem.disablePolygonOffset();
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.disableBlend();
    }

    // a soft band: clear at both edges, brightest along the middle
    private static void draw(BufferBuilder buffer, Matrix4f m, Ring r, float age) {
        float radius = RippleMath.radius(age), half = RippleMath.width(age) / 2, alpha = RippleMath.alpha(age) * r.strength;
        for (int i = 0; i < r.wet.length; i++) {
            if (!r.wet[i]) continue;
            float c1 = (float) Math.cos(RippleMath.angle(i)), s1 = (float) Math.sin(RippleMath.angle(i));
            float c2 = (float) Math.cos(RippleMath.angle(i + 1)), s2 = (float) Math.sin(RippleMath.angle(i + 1));
            band(buffer, m, r, c1, s1, c2, s2, Math.max(0f, radius - half), 0f, radius, alpha);
            band(buffer, m, r, c1, s1, c2, s2, radius, alpha, radius + half, 0f);
        }
    }

    private static void band(BufferBuilder buffer, Matrix4f m, Ring r, float c1, float s1, float c2, float s2,
                             float inner, float innerAlpha, float outer, float outerAlpha) {
        buffer.vertex(m, c1 * inner, 0, s1 * inner).color(r.red, r.green, r.blue, innerAlpha).endVertex();
        buffer.vertex(m, c1 * outer, 0, s1 * outer).color(r.red, r.green, r.blue, outerAlpha).endVertex();
        buffer.vertex(m, c2 * outer, 0, s2 * outer).color(r.red, r.green, r.blue, outerAlpha).endVertex();
        buffer.vertex(m, c2 * inner, 0, s2 * inner).color(r.red, r.green, r.blue, innerAlpha).endVertex();
    }

    @SubscribeEvent
    public static void onLevelUnload(LevelEvent.Unload event) {
        if (!event.getLevel().isClientSide()) return;
        RINGS.clear();
        NEXT.clear();
    }

    // for the dev autotest

    public static int sent() {
        return sent;
    }

    public static int rings() {
        return RINGS.size();
    }

    /** How many parts of the newest ring are over water. */
    public static int wetParts() {
        int n = 0;
        if (!RINGS.isEmpty()) for (boolean w : RINGS.get(RINGS.size() - 1).wet) if (w) n++;
        return n;
    }
}
