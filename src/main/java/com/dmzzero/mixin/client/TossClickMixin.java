package com.dmzzero.mixin.client;

import com.dmzzero.client.KiTossInput;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = Minecraft.class, priority = 900)
public abstract class TossClickMixin {
    @Inject(method = "startAttack", at = @At("HEAD"), cancellable = true, require = 0)
    private void dmzzero$toss(CallbackInfoReturnable<Boolean> cir) {
        if (KiTossInput.click()) cir.setReturnValue(false);
    }

    @ModifyVariable(method = "continueAttack", at = @At("HEAD"), argsOnly = true, require = 0)
    private boolean dmzzero$noPunchWhileTossing(boolean held) {
        return held && !KiTossInput.ready();
    }
}
