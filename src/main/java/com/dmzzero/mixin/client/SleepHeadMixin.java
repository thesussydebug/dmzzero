package com.dmzzero.mixin.client;

import com.dmzzero.client.SleepPose;
import com.dragonminez.client.model.DMZPlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.model.GeoModel;

@Mixin(value = DMZPlayerModel.class, remap = false)
public abstract class SleepHeadMixin {
    @Inject(method = "setCustomAnimations(Lnet/minecraft/client/player/AbstractClientPlayer;JLsoftware/bernie/geckolib/core/animation/AnimationState;)V",
            at = @At("RETURN"), require = 0)
    private void dmzzero$straightenHead(AbstractClientPlayer player, long instance, AnimationState<?> state, CallbackInfo ci) {
        if (SleepPose.liesFlat(player)) SleepPose.straightenHead((GeoModel<?>) (Object) this);
    }
}
