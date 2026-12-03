package com.dmzzero.mixin;

import com.dmzzero.blast.KiBlastLaser;
import com.dragonminez.common.init.entities.ki.KiLaserEntity;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(value = KiLaserEntity.class, remap = false)
public abstract class KiLaserBurstMixin {
    @Redirect(method = "explodeAndDie", require = 0, at = @At(value = "INVOKE", remap = true,
            target = "Lnet/minecraft/world/level/Level;explode(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/damagesource/DamageSource;Lnet/minecraft/world/level/ExplosionDamageCalculator;DDDFZLnet/minecraft/world/level/Level$ExplosionInteraction;Z)Lnet/minecraft/world/level/Explosion;"))
    private Explosion dmzzero$burst(Level level, Entity source, DamageSource damage, ExplosionDamageCalculator calculator,
                                    double x, double y, double z, float radius, boolean fire, Level.ExplosionInteraction blocks, boolean particles) {
        KiLaserEntity laser = (KiLaserEntity) (Object) this;
        if (!KiBlastLaser.swapped(laser)) return level.explode(source, damage, calculator, x, y, z, radius, fire, blocks, particles);
        KiBlastLaser.burst(laser, new Vec3(x, y, z), radius);
        return null;
    }
}
