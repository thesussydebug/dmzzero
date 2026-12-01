package com.dmzzero.climb;

import com.dmzzero.ZeroConfig;
import com.dragonminez.common.stats.StatsCapability;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.stats.StatsProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.ForgeConfigSpec;

public final class SpeedBoost {
    private SpeedBoost() {
    }

    public static double of(Player player, ForgeConfigSpec.BooleanValue enabled, ForgeConfigSpec.DoubleValue maxBoost) {
        if (!ZeroConfig.read(enabled, false)) return 1;
        StatsData data = StatsProvider.get(StatsCapability.INSTANCE, player).orElse(null);
        if (data == null || !data.getStatus().isHasCreatedCharacter()) return 1;
        return ClimbMath.factor(data.getSpeed(), ZeroConfig.read(maxBoost, 0.0));
    }
}
