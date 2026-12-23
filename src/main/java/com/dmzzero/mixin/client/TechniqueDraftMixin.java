package com.dmzzero.mixin.client;

import com.dmzzero.client.CombineChoice;
import com.dmzzero.twin.TwinRules;
import com.dragonminez.client.gui.character.TechniqueDraft;
import com.dragonminez.common.stats.techniques.KiAttackData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = TechniqueDraft.class, remap = false)
public abstract class TechniqueDraftMixin implements CombineChoice.Holder {
    @Shadow
    private int cast;
    @Shadow
    private int cooldown;
    @Shadow
    private float kiCost;
    @Shadow
    private float tpCost;
    @Shadow
    private int colorInterior;
    @Shadow
    private int colorExterior;
    @Shadow
    private int colorOutline;

    @Unique
    private CombineChoice dmzzero$choice;

    @Shadow
    public abstract KiAttackData buildTechnique();

    @Shadow
    public abstract double availableTrainingPoints();

    @Override
    public CombineChoice dmzzero$choice() {
        if (dmzzero$choice == null) dmzzero$choice = new CombineChoice();
        return dmzzero$choice;
    }

    @Inject(method = "setType", at = @At("HEAD"), require = 0)
    private void dmzzero$plainType(CallbackInfo ci) {
        dmzzero$choice().close();
    }

    @Inject(method = "typeKey", at = @At("HEAD"), cancellable = true, require = 0)
    private void dmzzero$combinedType(CallbackInfoReturnable<String> cir) {
        if (dmzzero$choice().combined()) cir.setReturnValue("gui.dmzzero.combine.type");
    }

    @Inject(method = "buildTechnique", at = @At("HEAD"), cancellable = true, require = 0)
    private void dmzzero$combinedLook(CallbackInfoReturnable<KiAttackData> cir) {
        if (dmzzero$choice().combined()) cir.setReturnValue(dmzzero$choice().look(colorInterior, colorExterior, colorOutline));
    }

    @Inject(method = "recompute", at = @At("TAIL"), require = 0)
    private void dmzzero$combinedCosts(CallbackInfo ci) {
        CombineChoice choice = dmzzero$choice();
        if (!choice.combined()) return;
        tpCost = choice.price();
        kiCost = choice.ki();
        cast = choice.castTicks();
        cooldown = choice.cooldownTicks();
    }

    @Inject(method = "canAfford", at = @At("HEAD"), cancellable = true, require = 0)
    private void dmzzero$affordBoth(CallbackInfoReturnable<Boolean> cir) {
        KiAttackData added = dmzzero$choice().addedTo(buildTechnique());
        if (added != null && availableTrainingPoints() < tpCost + TwinRules.price(added)) cir.setReturnValue(false);
    }
}
