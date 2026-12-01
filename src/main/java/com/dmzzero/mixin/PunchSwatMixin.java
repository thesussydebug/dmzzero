package com.dmzzero.mixin;

import com.dmzzero.swat.Swats;
import com.dragonminez.common.combat.logic.player.MeleeWindupTracker;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = MeleeWindupTracker.class, remap = false)
public abstract class PunchSwatMixin {
    @Inject(method = "registerStart", at = @At("RETURN"), require = 0)
    private static void dmzzero$swat(ServerPlayer player, int combo, int slot, long arrival, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValue()) Swats.swing(player, InteractionHand.MAIN_HAND);
    }
}
