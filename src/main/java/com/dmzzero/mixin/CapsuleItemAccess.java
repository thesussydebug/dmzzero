package com.dmzzero.mixin;

import com.dragonminez.common.init.item.consumables.CapsuleItem;
import com.dragonminez.common.init.item.consumables.CapsuleType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value = CapsuleItem.class, remap = false)
public interface CapsuleItemAccess {
    @Accessor("type")
    CapsuleType dmzzero$type();

    @Accessor("tierMultiplier")
    Integer dmzzero$tierMultiplier();
}
