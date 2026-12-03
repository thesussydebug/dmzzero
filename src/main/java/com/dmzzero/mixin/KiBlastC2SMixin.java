package com.dmzzero.mixin;

import com.dmzzero.blast.KiBlastLaser;
import com.dragonminez.common.network.C2S.KiBlastC2S;
import com.dragonminez.common.stats.StatsData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(value = KiBlastC2S.class, remap = false)
public abstract class KiBlastC2SMixin {
    @Redirect(method = "lambda$handle$0", require = 0, at = @At(value = "INVOKE", remap = true,
            target = "Lnet/minecraft/world/level/Level;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"))
    private static boolean dmzzero$laser(Level level, Entity blast, ServerPlayer player, KiBlastC2S packet, StatsData data) {
        return level.addFreshEntity(KiBlastLaser.shot(player, blast));
    }
}
