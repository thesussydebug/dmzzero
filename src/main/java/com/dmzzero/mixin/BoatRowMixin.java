package com.dmzzero.mixin;

import com.dmzzero.boats.RowSpeed;
import net.minecraft.world.entity.vehicle.Boat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Mixin(Boat.class)
public abstract class BoatRowMixin {
    @Shadow
    private Boat.Status status;

    @ModifyConstant(method = "controlBoat", constant = @Constant(floatValue = 0.04F), require = 0)
    private float dmzzero$row(float push) {
        return RowSpeed.push((Boat) (Object) this, status, push);
    }
}
