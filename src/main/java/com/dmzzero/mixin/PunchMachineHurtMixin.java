package com.dmzzero.mixin;

import com.dmzzero.punch.PunchChampion;
import com.dragonminez.common.init.entities.PunchMachineEntity;
import net.minecraft.world.damagesource.DamageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// dmz hands processHit only the damage and the player, so the damage source that says which technique hit is kept for it.
// hurt is a vanilla method, so this mixin remaps it, unlike PunchMachineMixin
@Mixin(PunchMachineEntity.class)
public abstract class PunchMachineHurtMixin {
    @Inject(method = "hurt", at = @At("HEAD"), require = 0)
    private void dmzzero$source(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
        if (!dmzzero$client()) PunchChampion.expect(source);
    }

    @Inject(method = "hurt", at = @At("RETURN"), require = 0)
    private void dmzzero$forget(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
        if (!dmzzero$client()) PunchChampion.expect(null);
    }

    // the client's copy never scores, and its thread must not touch what the server's is using
    private boolean dmzzero$client() {
        return ((PunchMachineEntity) (Object) this).level().isClientSide;
    }
}
