package com.dmzzero.mixin;

import net.minecraft.world.entity.item.ItemEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.UUID;

// who threw an item, even when they're no longer in the world (training copies; getOwner looks them up there), and the
// one player who may pick it up (senzu auto-store; vanilla has no getter)
@Mixin(ItemEntity.class)
public interface ItemEntityAccess {
    @Accessor("thrower")
    UUID dmzzero$thrower();

    @Accessor("target")
    UUID dmzzero$target();
}
