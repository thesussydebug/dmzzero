package com.dmzzero.mixin.client;

import com.dmzzero.client.SleepPose;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.core.object.PlayState;

@Mixin(value = AnimationController.class, remap = false)
public abstract class SleepPoseMixin {
    @Inject(method = "handleAnimationState", at = @At("HEAD"), cancellable = true, require = 0)
    private void dmzzero$lieFlat(AnimationState<?> state, CallbackInfoReturnable<PlayState> cir) {
        if (SleepPose.liesFlat(state.getAnimatable())) cir.setReturnValue(PlayState.STOP);
    }
}
