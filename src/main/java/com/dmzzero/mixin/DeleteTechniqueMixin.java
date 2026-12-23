package com.dmzzero.mixin;

import com.dmzzero.twin.CombinedAttacks;
import com.dragonminez.common.network.C2S.DeleteTechniqueC2S;
import com.dragonminez.common.stats.StatsData;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = DeleteTechniqueC2S.class, remap = false)
public abstract class DeleteTechniqueMixin {
    @Inject(method = "lambda$handle$0", at = @At("RETURN"), require = 0)
    private void dmzzero$forget(ServerPlayer player, StatsData data, CallbackInfo ci) {
        CombinedAttacks.prune(player, data);
    }
}
