package com.dmzzero.mixin;

import com.dmzzero.climb.LadderSpeed;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Mixin(LivingEntity.class)
public abstract class LadderSpeedMixin {
    @ModifyConstant(method = "handleRelativeFrictionAndCalculateMovement", constant = @Constant(doubleValue = 0.2), require = 0)
    private double dmzzero$climbUp(double push) {
        return LadderSpeed.up((LivingEntity) (Object) this, push);
    }

    @ModifyConstant(method = "handleOnClimbable", constant = @Constant(doubleValue = (double) -0.15F, ordinal = 2), require = 0)
    private double dmzzero$slideDown(double slide) {
        return LadderSpeed.down((LivingEntity) (Object) this, slide);
    }
}
