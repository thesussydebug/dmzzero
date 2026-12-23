package com.dmzzero.mixin;

import com.dmzzero.potential.ZenkaiPotential;
import com.dragonminez.common.stats.StatsData;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "com.dmzrevamp.racial.impl.SaiyanRpgZenkaiEvents", remap = false)
public abstract class OverhaulZenkaiMixin {

    @Inject(method = "getStatBonusPerStack", at = @At("RETURN"), cancellable = true, require = 0)
    private static void dmzzero$potential(StatsData data, CallbackInfoReturnable<Double> cir) {
        cir.setReturnValue(ZenkaiPotential.scale(data, cir.getReturnValueD(), "overhaul"));
    }

    @Inject(method = "awardZenkai", at = @At(value = "INVOKE", target = "Lcom/dmzrevamp/racial/PersistentRacialCooldown;markUsed(Lnet/minecraft/server/level/ServerPlayer;Lcom/dragonminez/common/stats/StatsData;Ljava/lang/String;Ljava/lang/String;I)V"), require = 0)
    private static void dmzzero$mayRaise(ServerPlayer player, StatsData data, CallbackInfo ci) {
        ZenkaiPotential.mayRaise(player);
    }
}
