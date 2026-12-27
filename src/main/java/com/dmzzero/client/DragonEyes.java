package com.dmzzero.client;

import com.dmzzero.DMZZero;
import com.dmzzero.ZeroConfig;
import com.dmzzero.dragon.DragonFace;
import com.dmzzero.dragon.EyeGlow;
import com.dragonminez.client.init.entities.renderer.DragonDBRenderer;
import com.dragonminez.common.init.entities.dragon.DragonWishEntity;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.event.GeoRenderEvent;
import software.bernie.geckolib.renderer.GeoRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

import java.util.Map;
import java.util.WeakHashMap;

@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID, value = Dist.CLIENT)
public final class DragonEyes extends GeoRenderLayer<DragonWishEntity> {
    private static final float UNIT = 1 / 16f;
    private static final float OFF_FACE = 0.08f;
    private static final float HALO = 0.65f;
    private static final float CORE = 0.35f;
    private static final int SLICES = 20;

    private final Map<DragonWishEntity, Integer> granted = new WeakHashMap<>();
    private final Matrix4f head = new Matrix4f();
    private boolean headSeen;

    private DragonEyes(GeoRenderer<DragonWishEntity> renderer) {
        super(renderer);
    }

    @SubscribeEvent
    public static void onLayers(GeoRenderEvent.Entity.CompileRenderLayers event) {
        if (event.getRenderer() instanceof DragonDBRenderer dragons) event.addLayer(new DragonEyes(dragons));
    }

    @Override
    public void renderForBone(PoseStack poses, DragonWishEntity dragon, GeoBone bone, RenderType type, MultiBufferSource buffers,
                              VertexConsumer buffer, float partialTick, int light, int overlay) {
        if (!"head".equals(bone.getName()) || !dragon.hasGrantedWish()) return;
        head.set(poses.last().pose());
        headSeen = true;
    }

    @Override
    public void render(PoseStack poses, DragonWishEntity dragon, BakedGeoModel model, RenderType type, MultiBufferSource buffers,
                       VertexConsumer buffer, float partialTick, int light, int overlay) {
        if (!headSeen) return;
        headSeen = false;
        DragonFace face = DragonFace.of(dragon.getDragonDefinitionId());
        if (face == null || !ZeroConfig.CLIENT.dragonEyes.get()) return;
        float age = dragon.tickCount - granted.computeIfAbsent(dragon, d -> d.tickCount) + partialTick;
        float bright = EyeGlow.bright(age, dragon.isFading() ? dragon.getFadeProgress(partialTick) : 0);
        if (bright <= 0) return;
        paint(buffers.getBuffer(RenderType.debugQuads()), face, bright);
        float reach = face.glow() * EyeGlow.size(age) * ZeroConfig.CLIENT.dragonEyeGlow.get().floatValue();
        if (reach > 0) shine(buffers.getBuffer(Glow.TYPE), face, reach, bright);
    }

    private void paint(VertexConsumer quads, DragonFace face, float bright) {
        float z = (face.front() - OFF_FACE) * UNIT;
        for (int side = -1; side <= 1; side += 2) {
            for (DragonFace.Patch patch : face.eye()) {
                float outer = -face.across(side, patch.outer()) * UNIT, inner = -face.across(side, patch.inner()) * UNIT;
                float bottom = patch.bottom() * UNIT, top = patch.top() * UNIT;
                quads.vertex(head, outer, bottom, z).color(1f, 0.1f, 0.08f, bright).endVertex();
                quads.vertex(head, inner, bottom, z).color(1f, 0.1f, 0.08f, bright).endVertex();
                quads.vertex(head, inner, top, z).color(1f, 0.1f, 0.08f, bright).endVertex();
                quads.vertex(head, outer, top, z).color(1f, 0.1f, 0.08f, bright).endVertex();
            }
        }
    }

    private void shine(VertexConsumer glow, DragonFace face, float reach, float bright) {
        float radius = reach * UNIT * head.transformDirection(new Vector3f(1, 0, 0)).length();
        for (int side = -1; side <= 1; side += 2) {
            Vector3f eye = head.transformPosition(new Vector3f(-face.across(side, face.eyeMiddle()), face.eyeHeight(), face.front()).mul(UNIT));
            eye.sub(new Vector3f(eye).normalize(radius * 0.5f));
            disc(glow, eye, radius, 1f, 0.08f, 0.05f, HALO * bright);
            disc(glow, eye, radius * CORE, 1f, 0.6f, 0.5f, HALO * bright);
        }
    }

    private static void disc(VertexConsumer glow, Vector3f at, float radius, float r, float g, float b, float alpha) {
        for (int i = 0; i < SLICES; i++) {
            float from = Mth.TWO_PI * i / SLICES, to = Mth.TWO_PI * (i + 1) / SLICES;
            glow.vertex(at.x, at.y, at.z).color(r, g, b, alpha).endVertex();
            glow.vertex(at.x + radius * Mth.cos(from), at.y + radius * Mth.sin(from), at.z).color(r, g, b, 0f).endVertex();
            glow.vertex(at.x + radius * Mth.cos(to), at.y + radius * Mth.sin(to), at.z).color(r, g, b, 0f).endVertex();
            glow.vertex(at.x, at.y, at.z).color(r, g, b, alpha).endVertex();
        }
    }

    private static final class Glow extends RenderType {
        static final RenderType TYPE = create(DMZZero.MOD_ID + "_eye_glow", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 1024, false, true,
                CompositeState.builder().setShaderState(RENDERTYPE_LIGHTNING_SHADER).setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                        .setWriteMaskState(COLOR_WRITE).setCullState(NO_CULL).createCompositeState(false));

        private Glow(String name, VertexFormat format, VertexFormat.Mode mode, int size, boolean crumbles, boolean sorts, Runnable setup, Runnable clear) {
            super(name, format, mode, size, crumbles, sorts, setup, clear);
        }
    }
}
