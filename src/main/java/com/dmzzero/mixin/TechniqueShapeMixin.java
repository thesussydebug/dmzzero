package com.dmzzero.mixin;

import com.dmzzero.twin.CombinedAttacks;
import com.dmzzero.twin.ShapedAttack;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.stats.techniques.KiAttackData;
import com.dragonminez.common.stats.techniques.TechniqueDispatcher;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = TechniqueDispatcher.class, remap = false)
public abstract class TechniqueShapeMixin {
    @ModifyVariable(method = "executeKiAttack", at = @At("HEAD"), argsOnly = true, require = 0)
    private static KiAttackData dmzzero$shape(KiAttackData attack, LivingEntity owner) {
        return CombinedAttacks.shaped(owner, attack);
    }

    @Inject(method = "executeKiAttack", at = @At("RETURN"), require = 0)
    private static void dmzzero$keepId(LivingEntity owner, Level level, KiAttackData attack, StatsData stats, float charge, CallbackInfoReturnable<Boolean> cir) {
        if (attack instanceof ShapedAttack shaped) CombinedAttacks.keepId(owner, shaped);
    }
}
