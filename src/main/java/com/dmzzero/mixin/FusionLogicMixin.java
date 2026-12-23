package com.dmzzero.mixin;

import com.dmzzero.fusion.FusionMoments;
import com.dmzzero.twin.CombinedAttacks;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.server.util.FusionLogic;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = FusionLogic.class, remap = false)
public abstract class FusionLogicMixin {
    @Inject(method = "endFusion", at = @At("HEAD"), require = 0)
    private static void dmzzero$split(ServerPlayer player, StatsData data, boolean forcedByDeath, CallbackInfo ci) {
        FusionMoments.splitting(player, data);
    }

    @Inject(method = "applyFusion", at = @At("TAIL"), require = 0)
    private static void dmzzero$share(ServerPlayer leader, ServerPlayer partner, StatsData leaderData, StatsData partnerData, String type, int leaderLevel, int partnerLevel, CallbackInfo ci) {
        CombinedAttacks.sync(leader);
    }

    @Inject(method = "clearFusionState", at = @At("TAIL"), require = 0)
    private static void dmzzero$unshare(StatsData data, CallbackInfo ci) {
        if (data.getPlayer() instanceof ServerPlayer player) CombinedAttacks.sync(player);
    }
}
