package com.dmzzero.mixin;

import com.dmzzero.moon.FakeMoons;
import com.dragonminez.common.init.entities.ki.KiBlastEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(KiBlastEntity.class)
public abstract class KiBlastMoonMixin {

    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void dmzzero$held(CallbackInfo ci) {
        if (FakeMoons.held((KiBlastEntity) (Object) this)) ci.cancel();
    }

    @ModifyConstant(method = "onKiTick", constant = @Constant(intValue = 400), remap = false)
    private int dmzzero$lasts(int ticks) {
        return FakeMoons.lasting((KiBlastEntity) (Object) this) ? Integer.MAX_VALUE : ticks;
    }
}
