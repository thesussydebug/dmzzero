package com.dmzzero.mixin;

import com.dmzzero.ZeroWishes;
import com.dragonminez.common.wish.WishManager;
import net.minecraft.server.MinecraftServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = WishManager.class, remap = false)
public abstract class WishManagerMixin {
    @Inject(method = "loadWishes(Lnet/minecraft/server/MinecraftServer;)V", at = @At("TAIL"), require = 0)
    private static void dmzzero$wishes(MinecraftServer server, CallbackInfo ci) {
        ZeroWishes.addAll();
    }
}
