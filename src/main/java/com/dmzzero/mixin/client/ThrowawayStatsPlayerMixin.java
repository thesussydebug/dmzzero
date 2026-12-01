package com.dmzzero.mixin.client;

import com.dmzzero.client.OwnStats;
import com.dragonminez.client.render.DMZPlayerRenderer;
import com.dragonminez.common.stats.StatsData;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

// the stats dmz builds here are thrown away: see OwnStats
@Mixin(value = DMZPlayerRenderer.class, remap = false)
public abstract class ThrowawayStatsPlayerMixin {
    @Redirect(require = 0, at = @At(value = "NEW", target = "Lcom/dragonminez/common/stats/StatsData;"),
            method = "render(Lnet/minecraft/client/player/AbstractClientPlayer;FFLcom/mojang/blaze3d/vertex/PoseStack;"
                    + "Lnet/minecraft/client/renderer/MultiBufferSource;I)V")
    private StatsData dmzzero$ownStats(Player player) {
        return OwnStats.of(player);
    }
}
