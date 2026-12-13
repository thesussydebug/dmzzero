package com.dmzzero.mixin;

import com.dmzzero.moon.GoldenOozaru;
import com.dragonminez.common.config.FormConfig;
import com.dragonminez.common.network.C2S.ExecuteActionC2S;
import com.dragonminez.common.stats.StatsData;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(value = ExecuteActionC2S.class, remap = false)
public abstract class ExecuteActionGoldenMixin {

    @Redirect(method = "instantTransformForm", at = @At(value = "INVOKE",
            target = "Lcom/dragonminez/common/util/TransformationsHelper;isOozaruForm(Lcom/dragonminez/common/config/FormConfig$FormData;)Z"))
    private static boolean dmzzero$goldenIsGated(FormConfig.FormData form, ServerPlayer player, StatsData data) {
        return GoldenOozaru.refusesInstant(form, data);
    }
}
