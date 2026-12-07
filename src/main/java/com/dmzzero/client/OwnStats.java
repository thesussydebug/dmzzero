package com.dmzzero.client;

import com.dragonminez.common.stats.StatsCapability;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.stats.StatsProvider;
import net.minecraft.world.entity.player.Player;

public final class OwnStats {
    private OwnStats() {
    }

    public static StatsData of(Player player) {
        StatsData own = StatsProvider.get(StatsCapability.INSTANCE, player).orElse(null);
        return own != null ? own : new StatsData(player);
    }
}
