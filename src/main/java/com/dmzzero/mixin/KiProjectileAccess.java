package com.dmzzero.mixin;

import com.dragonminez.common.init.entities.ki.AbstractKiProjectile;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(value = AbstractKiProjectile.class, remap = false)
public interface KiProjectileAccess {
    @Invoker("carveKiSphere")
    void dmzzero$carveKiSphere(BlockPos center, float radius, int flags);

    @Invoker("setTechniqueIdInternal")
    void dmzzero$setTechniqueId(String id, boolean animated);
}
