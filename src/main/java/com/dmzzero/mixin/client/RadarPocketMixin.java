package com.dmzzero.mixin.client;

import com.dmzzero.client.PocketRadar;
import com.dragonminez.client.events.RadarRenderEvent;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(value = RadarRenderEvent.class, remap = false)
public abstract class RadarPocketMixin {
    @ModifyVariable(method = "onRenderGameOverlay", at = @At("STORE"), ordinal = 0, require = 0)
    private static ItemStack dmzzero$radarInPocket(ItemStack mainHand) {
        return PocketRadar.shown(mainHand);
    }
}
