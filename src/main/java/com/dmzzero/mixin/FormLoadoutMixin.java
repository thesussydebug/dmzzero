package com.dmzzero.mixin;

import com.dmzzero.charge.LoadoutCharge;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.server.events.players.statuseffect.TransformStatusHandler;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = TransformStatusHandler.class, remap = false)
public abstract class FormLoadoutMixin {

    @Inject(method = "enforceFormLoadout", require = 0,
            at = @At(value = "INVOKE", target = "Lcom/dragonminez/common/stats/techniques/Techniques;restoreFormLoadout()Z"))
    private static void dmzzero$handBack(ServerPlayer player, StatsData data, CallbackInfo ci) {
        LoadoutCharge.handBack(data.getTechniques());
    }
}
