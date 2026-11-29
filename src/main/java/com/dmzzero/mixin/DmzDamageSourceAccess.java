package com.dmzzero.mixin;

import com.dragonminez.common.init.DMZDamageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

// dmz's strike damage names its strike ("strike_attack.wolf_fang") and its ki damage its type ("kiblast.wave"), for the death message only
@Mixin(value = DMZDamageSource.class, remap = false)
public interface DmzDamageSourceAccess {
    @Accessor("messageId")
    String dmzzero$messageId();
}
