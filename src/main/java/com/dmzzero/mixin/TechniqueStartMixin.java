package com.dmzzero.mixin;

import com.dmzzero.blast.KiBlastCharge;
import com.dragonminez.common.stats.techniques.KiAttackData;
import com.dragonminez.common.stats.techniques.TechniqueDispatcher;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = TechniqueDispatcher.class, remap = false)
public abstract class TechniqueStartMixin {
    @Inject(method = "canStartCharge", at = @At("HEAD"), cancellable = true, require = 0)
    private static void dmzzero$handsFull(Player player, KiAttackData attack, int target, CallbackInfoReturnable<Boolean> cir) {
        if (player instanceof ServerPlayer caster && KiBlastCharge.refusesTechnique(caster)) cir.setReturnValue(false);
    }
}
