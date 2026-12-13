package com.dmzzero.mixin;

import com.dmzzero.ZeroWishes;
import com.dragonminez.common.network.C2S.GrantWishC2S;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;
import java.util.function.Supplier;

@Mixin(value = GrantWishC2S.class, remap = false)
public abstract class GrantWishMixin {
    @Shadow
    @Final
    private int dragonEntityId;
    @Shadow
    @Final
    private List<Integer> selectedWishIndices;

    @Inject(method = "lambda$handle$0", at = @At("HEAD"), cancellable = true, require = 0)
    private void dmzzero$refuse(Supplier<NetworkEvent.Context> context, CallbackInfo ci) {
        ServerPlayer player = context.get().getSender();
        if (player != null && ZeroWishes.refused(player, dragonEntityId, selectedWishIndices)) ci.cancel();
    }
}
