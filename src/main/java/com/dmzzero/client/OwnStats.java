package com.dmzzero.client;

import com.dragonminez.common.stats.StatsCapability;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.stats.StatsProvider;
import net.minecraft.world.entity.player.Player;

// dmz draws a player with StatsProvider.get(...).orElse(new StatsData(player)) in 13 places, and java builds that whole
// character every time only for orElse to drop it. the ThrowawayStats mixins put this in place of the new one
// they name each method, as another mod's code merged into those classes may want new stats and keep them
public final class OwnStats {
    private OwnStats() {
    }

    /** The player's own stats, which is what orElse returns anyway. New ones only for a player who has none, as DMZ does. */
    public static StatsData of(Player player) {
        StatsData own = StatsProvider.get(StatsCapability.INSTANCE, player).orElse(null);
        return own != null ? own : new StatsData(player);
    }
}
