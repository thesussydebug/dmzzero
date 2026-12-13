package com.dmzzero.mixin;

import com.dragonminez.common.init.entities.ki.KiBlastEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value = KiBlastEntity.class, remap = false)
public interface KiBlastAccess {
    @Accessor("fakeMoonStartY")
    void dmzzero$setStartY(double y);

    @Accessor("fakeMoonFrozenTick")
    void dmzzero$setFrozenTick(int tick);
}
