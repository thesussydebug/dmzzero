package com.dmzzero.mixin.client;

import com.dragonminez.client.gui.character.util.ScaledScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value = ScaledScreen.class, remap = false)
public interface ScaledScreenAccess {
    @Accessor("uiScale")
    float dmzzero$uiScale();

    @Accessor("uiHeight")
    int dmzzero$uiHeight();
}
