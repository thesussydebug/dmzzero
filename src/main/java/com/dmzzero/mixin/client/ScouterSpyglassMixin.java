package com.dmzzero.mixin.client;

import com.dmzzero.client.ScouterSpyglass;
import com.dragonminez.client.gui.hud.ScouterHUD;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Mixin(value = ScouterHUD.class, remap = false)
public abstract class ScouterSpyglassMixin {
    @ModifyConstant(method = "renderInfo", constant = @Constant(doubleValue = 20.0), require = 0)
    private static double dmzzero$readRange(double normal) {
        return ScouterSpyglass.range(normal);
    }

    @ModifyConstant(method = "pickTarget", constant = @Constant(doubleValue = 50.0), require = 0)
    private static double dmzzero$aimRange(double normal) {
        return ScouterSpyglass.range(normal);
    }
}
