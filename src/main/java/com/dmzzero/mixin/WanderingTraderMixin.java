package com.dmzzero.mixin;

import com.dmzzero.village.TraderGoods;
import net.minecraft.world.entity.npc.WanderingTrader;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(WanderingTrader.class)
public abstract class WanderingTraderMixin {
    @Inject(method = "updateTrades", at = @At("TAIL"))
    private void dmzzero$dragonMineZGoods(CallbackInfo ci) {
        TraderGoods.stock((WanderingTrader) (Object) this);
    }
}
