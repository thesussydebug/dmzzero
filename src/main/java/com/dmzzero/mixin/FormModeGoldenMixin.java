package com.dmzzero.mixin;

import com.dmzzero.moon.GoldenOozaru;
import com.dragonminez.common.config.FormConfig;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.util.TransformationsHelper;
import com.dragonminez.server.events.players.actionmode.FormModeHandler;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(value = FormModeHandler.class, remap = false)
public abstract class FormModeGoldenMixin {

    @Redirect(method = "canCharge", at = @At(value = "INVOKE",
            target = "Lcom/dragonminez/common/util/TransformationsHelper;isOozaruForm(Lcom/dragonminez/common/config/FormConfig$FormData;)Z"))
    private boolean dmzzero$goldenIsGated(FormConfig.FormData form) {
        return TransformationsHelper.isOozaruForm(form) || GoldenOozaru.gated(form);
    }

    @Redirect(method = "canCharge", at = @At(value = "INVOKE",
            target = "Lcom/dragonminez/common/util/TransformationsHelper;shouldAutoChargeOozaru(Lnet/minecraft/world/entity/player/Player;Lcom/dragonminez/common/stats/StatsData;)Z"))
    private boolean dmzzero$goldenMoon(Player player, StatsData data) {
        return GoldenOozaru.mayCharge(player, data);
    }
}
