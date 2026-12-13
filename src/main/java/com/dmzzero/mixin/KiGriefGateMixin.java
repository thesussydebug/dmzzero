package com.dmzzero.mixin;

import com.dmzzero.impact.KiGrief;
import com.dragonminez.common.init.MainGameRules;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = MainGameRules.KiGriefGate.class, remap = false)
public abstract class KiGriefGateMixin {
    @Shadow
    @Final
    private Level level;

    @Shadow
    @Final
    private Entity source;

    @Inject(method = "canGrief", at = @At("HEAD"), cancellable = true, require = 0)
    private void dmzzero$claims(BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        if (KiGrief.claimRefuses(level, pos, source)) cir.setReturnValue(false);
    }
}
