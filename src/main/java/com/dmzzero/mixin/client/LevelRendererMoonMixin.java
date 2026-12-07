package com.dmzzero.mixin.client;

import com.dmzzero.client.MoonClient;
import net.minecraft.client.renderer.LevelRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Mixin(LevelRenderer.class)
public abstract class LevelRendererMoonMixin {

    @ModifyConstant(method = "renderSky", constant = @Constant(floatValue = 20.0F), require = 0)
    private float dmzzero$moonSize(float size) {
        return MoonClient.moonSize(size);
    }
}
