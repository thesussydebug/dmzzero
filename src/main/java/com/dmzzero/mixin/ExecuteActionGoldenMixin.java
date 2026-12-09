package com.dmzzero.mixin;

import com.dmzzero.moon.GoldenOozaru;
import com.dragonminez.common.config.FormConfig;
import com.dragonminez.common.network.C2S.ExecuteActionC2S;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(value = ExecuteActionC2S.class, remap = false)
public abstract class ExecuteActionGoldenMixin {

    @Redirect(method = "instantTransformForm", at = @At(value = "INVOKE",
            target = "Lcom/dragonminez/common/util/TransformationsHelper;isOozaruForm(Lcom/dragonminez/common/config/FormConfig$FormData;)Z"))
    private static boolean dmzzero$goldenIsGated(FormConfig.FormData form) {
        return GoldenOozaru.refusesInstant(form);
    }
}
