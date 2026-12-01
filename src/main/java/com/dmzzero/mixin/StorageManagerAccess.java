package com.dmzzero.mixin;

import com.dragonminez.server.storage.StorageManager;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(value = StorageManager.class, remap = false)
public interface StorageManagerAccess {
    @Invoker("applyLoadedData")
    static void dmzzero$apply(ServerPlayer player, CompoundTag data) {
        throw new AssertionError();
    }
}
