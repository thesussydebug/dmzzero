package com.dmzzero.mixin;

import com.dragonminez.common.init.DMZDamageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value = DMZDamageSource.class, remap = false)
public interface DmzDamageSourceAccess {
    @Accessor("messageId")
    String dmzzero$messageId();
}
