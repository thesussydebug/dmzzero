package com.dmzzero.client;

import com.dmzzero.DMZZero;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID, value = Dist.CLIENT)
public final class HealOutlines {
    private static final long[] NONE = new long[0];
    private static final float INSET = 0.002f;

    private static long[] spots = NONE;
    private static int ticksLeft;

    private HealOutlines() {
    }

    public static void show(long[] positions, int seconds) {
        spots = positions;
        ticksLeft = seconds * 20;
    }

    public static int shown() {
        return spots.length;
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || spots.length == 0) return;
        if (Minecraft.getInstance().level == null || --ticksLeft <= 0) spots = NONE;
    }

    @SubscribeEvent
    public static void onUnload(LevelEvent.Unload event) {
        if (event.getLevel().isClientSide()) spots = NONE;
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS || spots.length == 0) return;
        Minecraft mc = Minecraft.getInstance();
        Vec3 cam = event.getCamera().getPosition();
        PoseStack pose = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        VertexConsumer lines = buffers.getBuffer(RenderType.lines());
        for (long p : spots) {
            double x = BlockPos.getX(p) - cam.x, y = BlockPos.getY(p) - cam.y, z = BlockPos.getZ(p) - cam.z;
            LevelRenderer.renderLineBox(pose, lines, x + INSET, y + INSET, z + INSET, x + 1 - INSET, y + 1 - INSET, z + 1 - INSET,
                    1f, 0.62f, 0.2f, 0.9f);
        }
        buffers.endBatch(RenderType.lines());
    }
}
