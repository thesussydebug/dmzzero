package com.dmzzero.mixin.client;

import com.dmzzero.client.CombinedStats;
import com.dragonminez.client.gui.character.SkillsMenuScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(value = SkillsMenuScreen.class, remap = false)
public abstract class SkillsMenuCombinedMixin {
    @Shadow
    private String selectedSkill;

    @ModifyVariable(method = "renderTechniqueDetails", name = "scaledKiDamage", at = @At(value = "STORE", ordinal = 0), require = 0)
    private int dmzzero$damage(int own) {
        return CombinedStats.shownDamage(selectedSkill, own);
    }

    @ModifyVariable(method = "renderTechniqueDetails", name = "cooldownTicks", at = @At("LOAD"), require = 0)
    private int dmzzero$cooldown(int own) {
        return CombinedStats.shownCooldown(selectedSkill, own);
    }

    @ModifyArg(method = "renderTechniqueDetails", at = @At(value = "INVOKE", target = "Ljava/lang/Double;valueOf(D)Ljava/lang/Double;"), require = 0)
    private double dmzzero$ki(double own) {
        return CombinedStats.shownKi(selectedSkill, own);
    }
}
