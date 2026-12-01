package com.dmzzero.mixin.client;

import com.dmzzero.client.OwnStats;
import com.dragonminez.client.render.layer.DMZThirdPartyLayerForwarder;
import com.dragonminez.common.stats.StatsData;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

// the stats dmz builds here are thrown away: see OwnStats
@Mixin(value = DMZThirdPartyLayerForwarder.class, remap = false)
public abstract class ThrowawayStatsForwarderMixin {
    @Redirect(require = 0, at = @At(value = "NEW", target = "Lcom/dragonminez/common/stats/StatsData;"),
            method = "renderForBone(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/player/AbstractClientPlayer;"
                    + "Lsoftware/bernie/geckolib/cache/object/GeoBone;Lnet/minecraft/client/renderer/RenderType;"
                    + "Lnet/minecraft/client/renderer/MultiBufferSource;Lcom/mojang/blaze3d/vertex/VertexConsumer;FII)V")
    private StatsData dmzzero$ownStats(Player player) {
        return OwnStats.of(player);
    }
}
