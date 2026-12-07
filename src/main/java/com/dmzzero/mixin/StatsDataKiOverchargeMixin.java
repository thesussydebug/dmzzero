package com.dmzzero.mixin;

import com.dmzzero.charge.KiOvercharge;
import com.dragonminez.common.stats.StatsData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(value = StatsData.class, remap = false)
public abstract class StatsDataKiOverchargeMixin {
    @Redirect(method = "getMaxEnergy", at = @At(value = "INVOKE", target = "Ljava/lang/Math;min(FF)F"))
    private float dmzzero$overcharge(float total, float limit) {
        return KiOvercharge.capacity((StatsData) (Object) this, Math.min(total, limit));
    }
}
