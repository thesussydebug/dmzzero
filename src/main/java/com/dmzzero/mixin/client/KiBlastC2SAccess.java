package com.dmzzero.mixin.client;

import com.dragonminez.common.network.C2S.KiBlastC2S;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value = KiBlastC2S.class, remap = false)
public interface KiBlastC2SAccess {
    @Accessor("volley")
    boolean dmzzero$volley();

    @Accessor("colorMain")
    int dmzzero$colorMain();

    @Accessor("colorBorder")
    int dmzzero$colorBorder();
}
