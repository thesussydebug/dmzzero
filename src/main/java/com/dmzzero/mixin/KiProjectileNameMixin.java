package com.dmzzero.mixin;

import com.dragonminez.common.init.entities.ki.AbstractKiProjectile;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(value = AbstractKiProjectile.class, remap = false)
public abstract class KiProjectileNameMixin extends Projectile {
    protected KiProjectileNameMixin(EntityType<? extends Projectile> type, Level level) {
        super(type, level);
    }

    @Override
    public Component getDisplayName() {
        return isCustomNameVisible() ? super.getDisplayName() : getType().getDescription();
    }
}
