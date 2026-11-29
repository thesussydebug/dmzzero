package com.dmzzero.mixin;

import com.dmzzero.chamber.Training;
import com.dragonminez.common.init.entities.sagas.DBSagasEntity;
import net.minecraft.world.damagesource.DamageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// dmz's fighters start a transformation on a lethal hit before forge's attack event, and only skip a teammate's hit while
// the hitter is alive. a blast whose copy is gone has no owner, so this turns it away first, as Training.onAttack would.
// hurt is a vanilla method, so this mixin remaps it
@Mixin(DBSagasEntity.class)
public abstract class SagaCopyHurtMixin {
    @Inject(method = "hurt", at = @At("HEAD"), cancellable = true, require = 0)
    private void dmzzero$copyBlow(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
        if (Training.isCopy((DBSagasEntity) (Object) this) && Training.trainer(source) != null) cir.setReturnValue(false);
    }
}
