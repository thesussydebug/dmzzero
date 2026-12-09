package com.dmzzero.mixin;

import com.dmzzero.moon.GoldenOozaru;
import com.dmzzero.moon.MoonLook;
import com.dmzzero.moon.MoonState;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.util.TransformationsHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = TransformationsHelper.class, remap = false)
public abstract class TransformationsMoonMixin {

    @Inject(method = "isLookingAtMoon", at = @At("HEAD"), cancellable = true, require = 0)
    private static void dmzzero$lookingAtMoon(Player player, CallbackInfoReturnable<Boolean> cir) {
        if (player == null) return;
        if (MoonState.gone(player.level())) cir.setReturnValue(false);
        else if (MoonLook.moonOnly()) cir.setReturnValue(MoonLook.lookingAt(player));
    }

    @Inject(method = "isFullMoon", at = @At("HEAD"), cancellable = true, require = 0)
    private static void dmzzero$anyMoon(Level level, CallbackInfoReturnable<Boolean> cir) {
        if (MoonLook.anyMoon(level)) cir.setReturnValue(true);
    }

    @Redirect(method = "shouldAutoChargeOozaru", require = 0,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;isNight()Z", remap = true))
    private static boolean dmzzero$night(Level level) {
        return MoonLook.night(level);
    }

    @Inject(method = "shouldAutoChargeOozaru", at = @At("RETURN"), cancellable = true, require = 0)
    private static void dmzzero$golden(Player player, StatsData data, CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValueZ() && GoldenOozaru.autoCharges(player, data, isLookingAtFakeMoon(player))) cir.setReturnValue(true);
    }

    @Shadow
    private static boolean isLookingAtFakeMoon(Player player) {
        throw new AssertionError();
    }
}
