package com.dmzzero.mixin;

import com.dmzzero.potential.UltraTp;
import com.dragonminez.common.events.DMZEvent;
import com.dragonminez.common.stats.character.Resources;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.LocalCapture;

@Mixin(value = Resources.class, remap = false)
public abstract class ResourcesTpMixin {

    @Inject(method = "addTrainingPoints(DZZ)V", at = @At("HEAD"))
    private void dmzzero$enter(double tp, boolean boosted, boolean shared, CallbackInfo ci) {
        UltraTp.enter();
    }

    @Inject(method = "addTrainingPoints(DZZ)V", at = @At("RETURN"))
    private void dmzzero$leave(double tp, boolean boosted, boolean shared, CallbackInfo ci) {
        UltraTp.leave();
    }

    @Inject(method = "addTrainingPoints(DZZ)V", locals = LocalCapture.CAPTURE_FAILHARD,
            at = @At(value = "INVOKE", target = "Lcom/dragonminez/common/events/DMZEvent$TPGainEvent;getTpGain()I"))
    private void dmzzero$late(double tp, boolean boosted, boolean shared, CallbackInfo ci, double old, DMZEvent.TPGainEvent event) {
        UltraTp.apply(event);
    }

    @Inject(method = "addTrainingPoints(DZZ)V", at = @At("TAIL"), locals = LocalCapture.CAPTURE_FAILHARD)
    private void dmzzero$settle(double tp, boolean boosted, boolean shared, CallbackInfo ci, double old, DMZEvent.TPGainEvent event) {
        UltraTp.settle((Resources) (Object) this, old, event);
    }
}
