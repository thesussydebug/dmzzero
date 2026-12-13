package com.dmzzero;

import com.dmzzero.compat.FtbChunks;
import com.dragonminez.common.config.ConfigManager;
import com.dragonminez.common.stats.StatsCapability;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.stats.StatsProvider;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

public final class Pvp {
    private Pvp() {
    }

    public static boolean shielded(ServerPlayer attacker, Player victim) {
        return newcomer(victim) || ZeroConfig.SERVER.ftbClaims.get() && FtbChunks.blocksPvp(attacker, victim);
    }

    public static boolean newcomer(Player player) {
        if (!(player instanceof ServerPlayer)) return false;
        if (!Boolean.TRUE.equals(ConfigManager.getServerConfig().getGameplay().getForceCharacterCreation())) return false;
        StatsData data = StatsProvider.get(StatsCapability.INSTANCE, player).orElse(null);
        return data != null && !data.getStatus().isHasCreatedCharacter();
    }
}
