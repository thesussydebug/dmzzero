package com.dmzzero.charge;

import com.dragonminez.common.init.entities.ki.AbstractKiProjectile;
import net.minecraft.server.level.ServerPlayer;

import java.util.Comparator;
import java.util.List;

public final class OwnKi {
    private static final double SEARCH = 48;

    private OwnKi() {
    }

    public static AbstractKiProjectile newest(ServerPlayer player, String techniqueId) {
        return all(player, techniqueId).stream().min(Comparator.comparingInt(shot -> shot.tickCount)).orElse(null);
    }

    public static List<AbstractKiProjectile> charging(ServerPlayer player, String techniqueId) {
        return all(player, techniqueId).stream().filter(shot -> !shot.isFiring()).toList();
    }

    private static List<AbstractKiProjectile> all(ServerPlayer player, String techniqueId) {
        return player.serverLevel().getEntitiesOfClass(AbstractKiProjectile.class, player.getBoundingBox().inflate(SEARCH),
                shot -> player.getUUID().equals(shot.getOwnerUUID()) && techniqueId.equals(shot.getTechniqueId()));
    }
}
