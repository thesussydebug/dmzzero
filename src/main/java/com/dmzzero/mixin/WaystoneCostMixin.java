package com.dmzzero.mixin;

import com.dmzzero.compat.Waystones;
import net.blay09.mods.waystones.api.IWaystone;
import net.blay09.mods.waystones.api.IWaystoneTeleportContext;
import net.blay09.mods.waystones.core.WarpMode;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "net.blay09.mods.waystones.core.PlayerWaystoneManager", remap = false)
public abstract class WaystoneCostMixin {

    @Inject(method = "getExperienceLevelCost", at = @At("RETURN"), cancellable = true, require = 0)
    private static void dmzzero$ki(Entity entity, IWaystone waystone, WarpMode mode, IWaystoneTeleportContext context,
                                   CallbackInfoReturnable<Integer> cir) {
        int levels = cir.getReturnValueI();
        int paid = Waystones.priced(entity, levels);
        if (paid != levels) cir.setReturnValue(paid);
    }
}
