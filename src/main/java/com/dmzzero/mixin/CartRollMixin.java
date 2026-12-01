package com.dmzzero.mixin;

import com.dmzzero.carts.CartPunch;
import net.minecraft.world.entity.vehicle.AbstractMinecart;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Mixin(AbstractMinecart.class)
public abstract class CartRollMixin {
    @ModifyConstant(method = "applyNaturalSlowdown", constant = @Constant(doubleValue = 0.96), require = 0)
    private double dmzzero$roll(double usual) {
        return CartPunch.slowdown((AbstractMinecart) (Object) this, usual);
    }
}
