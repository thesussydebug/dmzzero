package com.dmzzero.mixin;

import com.dmzzero.potential.ZenkaiPotential;
import com.dragonminez.common.config.GeneralServerConfig;
import com.dragonminez.common.racial.impl.SaiyanZenkai;
import com.dragonminez.common.stats.StatsData;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = SaiyanZenkai.class, remap = false)
public abstract class SaiyanZenkaiMixin {

    @ModifyArg(method = {"trigger", "applyTemporaryBuff"}, at = @At(value = "INVOKE",
            target = "Lcom/dragonminez/common/racial/impl/SaiyanZenkai;applyBuff(Lcom/dragonminez/common/stats/StatsData;Lcom/dragonminez/common/config/GeneralServerConfig$SaiyanRacialConfig;DZDJ)V"),
            index = 2)
    private static double dmzzero$potential(StatsData data, GeneralServerConfig.SaiyanRacialConfig config, double buffPct,
                                            boolean isMaxBuff, double potency, long gameTime) {
        return ZenkaiPotential.scale(data, buffPct, "dmz");
    }

    @Inject(method = "trigger", at = @At("TAIL"))
    private static void dmzzero$mayRaise(ServerPlayer player, StatsData data, GeneralServerConfig.SaiyanRacialConfig config, double potency,
                                         boolean isMaxBuff, CallbackInfo ci) {
        ZenkaiPotential.mayRaise(player);
    }
}
