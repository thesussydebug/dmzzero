package com.dmzzero.mixin;

import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Mob.class)
public interface MobAccess {
    @Invoker("shouldDespawnInPeaceful")
    boolean dmzzero$despawnsInPeaceful();
}
