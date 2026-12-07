package com.dmzzero.mixin;

import com.dmzzero.beam.CombinedBeams;
import com.dragonminez.common.init.entities.ki.KiWaveEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(KiWaveEntity.class)
public abstract class KiWaveMixin {

    @ModifyVariable(method = "tick", at = @At("STORE"), name = "targetLen")
    private float dmzzero$heldAtMeetingPoint(float length) {
        return CombinedBeams.capLength((KiWaveEntity) (Object) this, length);
    }
}
