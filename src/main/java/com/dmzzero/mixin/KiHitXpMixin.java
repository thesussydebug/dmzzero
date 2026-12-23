package com.dmzzero.mixin;

import com.dmzzero.twin.TwinFire;
import com.dragonminez.common.init.entities.ki.AbstractKiProjectile;
import com.dragonminez.common.stats.StatsData;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(value = AbstractKiProjectile.class, remap = false)
public abstract class KiHitXpMixin {
    @ModifyVariable(method = "lambda$onSuccessfulHit$2", at = @At("STORE"), name = "hitXp", require = 0)
    private int dmzzero$split(int hitXp, String techId, Entity target, StatsData stats) {
        return TwinFire.split(stats, (Entity) (Object) this, hitXp);
    }
}
