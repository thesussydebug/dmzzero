package com.dmzzero.mixin;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.ShulkerBullet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.UUID;

@Mixin(ShulkerBullet.class)
public interface ShulkerBulletAccess {
    @Accessor("finalTarget")
    void dmzzero$setFinalTarget(Entity target);

    @Accessor("targetId")
    void dmzzero$setTargetId(UUID id);
}
