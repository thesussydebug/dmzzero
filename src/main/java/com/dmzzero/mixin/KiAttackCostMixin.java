package com.dmzzero.mixin;

import com.dmzzero.form.KiMastery;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.stats.techniques.KiAttackData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(value = KiAttackData.class, remap = false)
public abstract class KiAttackCostMixin {
    @Redirect(method = "getCalculatedCost(Lcom/dragonminez/common/stats/StatsData;)D", require = 0,
            at = @At(value = "INVOKE", target = "Ljava/lang/Math;max(DD)D", ordinal = 1))
    private double dmzzero$mastered(double floor, double cost, StatsData data) {
        return Math.max(floor, cost) * KiMastery.costFactor(data);
    }
}
