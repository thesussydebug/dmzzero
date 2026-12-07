package com.dmzzero.mixin;

import com.dmzzero.chamber.ChamberMath;
import com.dmzzero.chamber.ClientChamber;
import com.dmzzero.chamber.HtcOnTop;
import com.dmzzero.potential.ClientPotential;
import com.dmzzero.potential.Potential;
import com.dragonminez.common.config.TpSource;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.server.world.dimension.HTCDimension;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = StatsData.class, remap = false)
public abstract class StatsDataHtcTpMixin {
    @Unique
    private double dmzzero$sourceHtc = 1.0;
    @Unique
    private double dmzzero$totalHtc = 1.0;

    @Inject(method = "getTpSourceMultiplier", at = @At("HEAD"), require = 0)
    private void dmzzero$sourceStart(TpSource source, CallbackInfoReturnable<Double> cir) {
        dmzzero$sourceHtc = 1.0;
    }

    @Redirect(method = "getTpSourceMultiplier", require = 0, at = @At(value = "INVOKE",
            target = "Lcom/dragonminez/common/stats/StatsData;getTpHTCMultiplier()D"))
    private double dmzzero$leaveHtcOutOfSource(StatsData data) {
        double htc = data.getTpHTCMultiplier();
        if (htc == 1.0 || !HtcOnTop.on() || !data.getPlayer().level().dimension().equals(HTCDimension.HTC_KEY)) return htc;
        dmzzero$sourceHtc = htc;
        return 1.0;
    }

    @Redirect(method = "getTpSourceMultiplier", require = 0, at = @At(value = "INVOKE", target = "Ljava/lang/Math;max(DD)D"))
    private double dmzzero$sourceOnTop(double floor, double sum) {
        double value = Math.max(floor, sum);
        return dmzzero$sourceHtc != 1.0 ? ChamberMath.htcOnTop(value, dmzzero$sourceHtc) : value;
    }

    @Inject(method = "getTpTotalMultiplier", at = @At("HEAD"), require = 0)
    private void dmzzero$totalStart(CallbackInfoReturnable<Double> cir) {
        dmzzero$totalHtc = 1.0;
    }

    @Redirect(method = "getTpAdditiveMultiplier", require = 0, at = @At(value = "INVOKE",
            target = "Lcom/dragonminez/common/stats/StatsData;getTpHTCMultiplier()D"))
    private double dmzzero$leaveHtcOutOfTotal(StatsData data) {
        double htc = data.getTpHTCMultiplier();
        if (htc == 1.0 || !HtcOnTop.on() || !data.getPlayer().level().dimension().equals(HTCDimension.HTC_KEY)) return htc;
        dmzzero$totalHtc = htc;
        return 1.0;
    }

    @Redirect(method = "getTpTotalMultiplier", require = 0, at = @At(value = "INVOKE", target = "Ljava/lang/Math;max(DD)D"))
    private double dmzzero$totalOnTop(double floor, double sum) {
        double value = Math.max(floor, sum);
        if (dmzzero$totalHtc != 1.0) value = ChamberMath.htcOnTop(value, dmzzero$totalHtc);
        Player player = ((StatsData) (Object) this).getPlayer();
        if (player != null && player.level().isClientSide()) value *= Potential.tpMultiplier(ClientPotential.get()) * ClientChamber.tpMultiplier();
        return value;
    }
}
