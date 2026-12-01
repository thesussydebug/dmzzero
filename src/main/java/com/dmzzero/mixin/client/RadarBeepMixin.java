package com.dmzzero.mixin.client;

import com.dmzzero.client.RadarBeep;
import com.dragonminez.client.events.RadarRenderEvent;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Mixin(value = RadarRenderEvent.class, remap = false)
public abstract class RadarBeepMixin {
    @Inject(method = "renderRadar", at = @At("HEAD"), require = 0)
    private static void dmzzero$beep(GuiGraphics graphics, Player player, List<BlockPos> balls, int range, int x, int y, boolean distances, CallbackInfo ci) {
        RadarBeep.drawn(balls, range);
    }
}
