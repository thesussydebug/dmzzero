package com.dmzzero.mixin;

import com.dmzzero.blast.KiBlastLaser;
import com.dragonminez.common.init.entities.ki.KiLaserEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Mixin(KiLaserEntity.class)
public abstract class KiLaserReachMixin {
    @ModifyConstant(method = "tick", require = 0, constant = @Constant(doubleValue = 250.0))
    private double dmzzero$reach(double reach) {
        return KiBlastLaser.reach((KiLaserEntity) (Object) this, reach);
    }
}
