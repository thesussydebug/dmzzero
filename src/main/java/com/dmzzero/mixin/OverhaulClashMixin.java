package com.dmzzero.mixin;

import com.dmzzero.twin.TwinFire;
import com.dragonminez.common.combat.clash.ClashParticipant;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Pseudo
@Mixin(targets = "com.dmzrevamp.revamp.ki.KiClashTeams", remap = false)
public abstract class OverhaulClashMixin {

    @ModifyVariable(method = "applyMomentumBurst", at = @At("HEAD"), argsOnly = true, ordinal = 0, require = 0)
    private static float dmzzero$push(float burst, ClashParticipant presser) {
        return TwinFire.push(presser.beam(), burst);
    }
}
