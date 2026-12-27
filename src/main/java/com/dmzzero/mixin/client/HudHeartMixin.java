package com.dmzzero.mixin.client;

import com.dmzzero.client.HealthTint;
import com.dragonminez.client.gui.hud.AlternativeHUD;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(value = AlternativeHUD.class, remap = false)
public abstract class HudHeartMixin {
    @ModifyVariable(method = "lambda$render$1", name = "hpColor", require = 0, at = @At(value = "INVOKE_ASSIGN",
            target = "Lcom/dragonminez/client/gui/hud/HudPlayerState;healthColor(F)I"))
    private static int dmzzero$heart(int rgb) {
        return HealthTint.of(rgb);
    }
}
