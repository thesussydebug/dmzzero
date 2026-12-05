package com.dmzzero.mixin;

import com.dmzzero.heal.Hangings;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.decoration.HangingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = HangingEntity.class, priority = 1001)
public abstract class HangingEntityMixin {
    @Inject(method = "tick", cancellable = true, require = 0,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/decoration/HangingEntity;discard()V"))
    private void dmzzero$keep(CallbackInfo ci) {
        if (Hangings.keep((HangingEntity) (Object) this)) ci.cancel();
    }

    @Inject(method = "hurt", cancellable = true,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/decoration/HangingEntity;kill()V"))
    private void dmzzero$keepBlasted(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
        if (Hangings.keepBlasted((HangingEntity) (Object) this, source)) cir.setReturnValue(true);
    }
}
