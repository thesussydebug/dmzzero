package com.dmzzero.mixin.client;

import com.dmzzero.client.CombinedStats;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Pseudo
@Mixin(targets = "com.yami.dmzsparking.client.menu.frame.SkillsPage", remap = false)
public abstract class SparkingSkillsCombinedMixin {
    @Shadow
    private String selected;

    @ModifyVariable(method = "techRows", name = "damage", at = @At(value = "STORE", ordinal = 0), require = 0)
    private int dmzzero$damage(int own) {
        return CombinedStats.shownDamage(selected, own);
    }

    @ModifyVariable(method = "techRows", name = "cooldown", at = @At("LOAD"), require = 0)
    private int dmzzero$cooldown(int own) {
        return CombinedStats.shownCooldown(selected, own);
    }

    @ModifyArg(method = "techRows", at = @At(value = "INVOKE", target = "Ljava/lang/Double;valueOf(D)Ljava/lang/Double;"), require = 0)
    private double dmzzero$ki(double own) {
        return CombinedStats.shownKi(selected, own);
    }
}
