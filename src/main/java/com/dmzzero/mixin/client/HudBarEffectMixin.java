package com.dmzzero.mixin.client;

import com.dmzzero.client.HealthTint;
import com.dragonminez.client.gui.hud.HudBar;
import com.dragonminez.client.gui.hud.HudStatNumberAnimator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = HudBar.class, remap = false)
public abstract class HudBarEffectMixin {
    @Unique
    private boolean dmzzero$ownHealth;

    @Inject(method = "<init>", at = @At("RETURN"), require = 0)
    private void dmzzero$health(HudStatNumberAnimator.StatKind kind, CallbackInfo ci) {
        dmzzero$ownHealth = kind == HudStatNumberAnimator.StatKind.HEALTH;
    }

    @ModifyVariable(method = {
            "draw(Lnet/minecraft/client/gui/GuiGraphics;Lcom/dragonminez/client/gui/hud/HudSprites$BarSkin;FFFFIF)V",
            "drawFill(Lnet/minecraft/client/gui/GuiGraphics;Lcom/dragonminez/client/gui/hud/HudSprites$Sprite;Lcom/dragonminez/client/gui/hud/HudSprites$Sprite;FFFFIF)V"},
            at = @At("HEAD"), argsOnly = true, ordinal = 0, require = 0)
    private int dmzzero$effect(int rgb) {
        return dmzzero$ownHealth ? HealthTint.of(rgb) : rgb;
    }
}
