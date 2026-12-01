package com.dmzzero.client;

import com.dmzzero.DMZZero;
import com.dmzzero.garden.CropHarvest;
import com.dmzzero.garden.HarvestSweep;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID, value = Dist.CLIENT)
public final class HarvestKey {
    private static final HarvestSweep SWEEP = new HarvestSweep();

    private HarvestKey() {
    }

    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
    public static void onUseBlock(PlayerInteractEvent.RightClickBlock event) {
        if (!event.getLevel().isClientSide() || !event.isCanceled() || !event.getCancellationResult().consumesAction()) return;
        if (CropHarvest.picks(event.getEntity(), event.getLevel(), event.getPos())) SWEEP.picked(event.getPos().asLong());
    }

    @SubscribeEvent
    public static void onUseKey(InputEvent.InteractionKeyMappingTriggered event) {
        if (!event.isUseItem() || SWEEP.lets(aimsAtCrop(), aimedAt())) return;
        event.setCanceled(true);
        event.setSwingHand(false);
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase == TickEvent.Phase.END && !Minecraft.getInstance().options.keyUse.isDown()) SWEEP.released();
    }

    private static boolean aimsAtCrop() {
        Minecraft mc = Minecraft.getInstance();
        BlockPos pos = aimed(mc.hitResult);
        return pos != null && CropHarvest.picks(mc.player, mc.level, pos);
    }

    private static long aimedAt() {
        BlockPos pos = aimed(Minecraft.getInstance().hitResult);
        return pos == null ? BlockPos.ZERO.asLong() : pos.asLong();
    }

    private static BlockPos aimed(HitResult hit) {
        return hit instanceof BlockHitResult block && hit.getType() == HitResult.Type.BLOCK ? block.getBlockPos() : null;
    }
}
