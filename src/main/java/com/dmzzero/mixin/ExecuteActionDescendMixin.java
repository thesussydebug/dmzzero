package com.dmzzero.mixin;

import com.dmzzero.moon.OozaruHold;
import com.dragonminez.common.network.C2S.ExecuteActionC2S;
import com.dragonminez.common.stats.StatsData;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ExecuteActionC2S.class, remap = false)
public abstract class ExecuteActionDescendMixin {
    @Shadow
    @Final
    private boolean rightClick;

    @Inject(method = "lambda$handle$0", cancellable = true, require = 0, at = @At(value = "INVOKE",
            target = "Lcom/dragonminez/common/util/TransformationsHelper;isInScriptedForm(Lcom/dragonminez/common/stats/StatsData;)Z"))
    private void dmzzero$holdOozaru(ServerPlayer player, StatsData data, CallbackInfo ci) {
        if (OozaruHold.refuses(player, data, rightClick)) ci.cancel();
    }
}
