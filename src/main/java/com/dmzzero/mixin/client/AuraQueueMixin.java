package com.dmzzero.mixin.client;

import com.dmzzero.client.OtherAuras;
import com.dragonminez.client.render.util.PlayerEffectQueue;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.player.AbstractClientPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import software.bernie.geckolib.cache.object.BakedGeoModel;

@Mixin(value = PlayerEffectQueue.class, remap = false)
public class AuraQueueMixin {
    @Inject(method = "addAura", at = @At("HEAD"), cancellable = true, require = 0)
    private static void dmzzero$hide(AbstractClientPlayer player, BakedGeoModel model, PoseStack pose, float partialTick, int light, CallbackInfo ci) {
        if (OtherAuras.hidden(player)) ci.cancel();
    }
}
