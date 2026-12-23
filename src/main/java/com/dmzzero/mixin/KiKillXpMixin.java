package com.dmzzero.mixin;

import com.dmzzero.twin.TwinFire;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.server.events.players.StatsEvents;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(value = StatsEvents.class, remap = false)
public abstract class KiKillXpMixin {
    @ModifyVariable(method = "grantTechniqueKillXp", at = @At("STORE"), name = "xpGain", require = 0)
    private static int dmzzero$split(int xpGain, StatsData data, Entity shot) {
        return TwinFire.split(data, shot, xpGain);
    }
}
