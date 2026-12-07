package com.dmzzero.mixin.client;

import com.dmzzero.light.AuraLightClient;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(LevelRenderer.class)
public abstract class LevelRendererLightMixin {

    @ModifyVariable(method = "getLightColor(Lnet/minecraft/world/level/BlockAndTintGetter;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/BlockPos;)I",
            at = @At(value = "INVOKE_ASSIGN", ordinal = 1,
                    target = "Lnet/minecraft/world/level/BlockAndTintGetter;getBrightness(Lnet/minecraft/world/level/LightLayer;Lnet/minecraft/core/BlockPos;)I"),
            ordinal = 1)
    private static int dmzzero$auraLight(int blockLight, BlockAndTintGetter level, BlockState state, BlockPos pos) {
        return Math.max(blockLight, AuraLightClient.lightAt(pos.getX(), pos.getY(), pos.getZ()));
    }
}
