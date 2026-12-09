package com.dmzzero;

import com.dragonminez.common.config.ConfigManager;
import com.dragonminez.common.config.TpSource;
import com.dragonminez.common.network.StatsDeltaSync;
import com.dragonminez.common.stats.StatsData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;

public final class KillTp {
    private KillTp() {
    }

    public static double of(LivingEntity victim) {
        var gameplay = ConfigManager.getServerConfig().getGameplay();
        return gameplay.getTpPerHit() + victim.getMaxHealth() * gameplay.getTpHealthRatio();
    }

    public static int pay(ServerPlayer player, StatsData data, int tp) {
        double before = data.getResources().getTrainingPointsExact();
        data.getResources().addBoostedTrainingPoints(data.applyTpBoosts(TpSource.KILL, tp));
        StatsDeltaSync.markDirty(player);
        return (int) Math.round(data.getResources().getTrainingPointsExact() - before);
    }
}
