package com.dmzzero.mixin;

import com.dmzzero.lift.Carries;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(Entity.class)
public abstract class EntityCarriedSaveMixin {
    @Redirect(method = {"shouldBeSaved", "save"}, require = 0,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;isPassenger()Z"))
    private boolean dmzzero$riding(Entity self) {
        return self.isPassenger() && !Carries.heldByPlayer(self);
    }
}
