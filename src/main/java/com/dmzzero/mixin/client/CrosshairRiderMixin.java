package com.dmzzero.mixin.client;

import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

import java.util.function.Predicate;

@Mixin(value = GameRenderer.class, priority = 900)
public abstract class CrosshairRiderMixin {
    @ModifyArg(method = "pick(F)V", require = 0, index = 4, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/projectile/ProjectileUtil;getEntityHitResult(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;D)Lnet/minecraft/world/phys/EntityHitResult;"))
    private Predicate<Entity> dmzzero$skipOwnRiders(Entity camera, Vec3 from, Vec3 to, AABB box, Predicate<Entity> pickable, double reachSqr) {
        return camera.isVehicle() ? pickable.and(e -> !camera.hasIndirectPassenger(e)) : pickable;
    }
}
