package com.dmzzero.climb;

import com.dmzzero.ZeroConfig;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

public final class LadderSpeed {
    private LadderSpeed() {
    }

    public static double up(LivingEntity climber, double push) {
        return ClimbMath.up(push, factor(climber));
    }

    public static double down(LivingEntity climber, double slide) {
        return ClimbMath.down(slide, factor(climber));
    }

    private static double factor(LivingEntity climber) {
        if (!(climber instanceof Player player) || !player.onClimbable()) return 1;
        return SpeedBoost.of(player, ZeroConfig.SERVER.ladderSpeed, ZeroConfig.SERVER.ladderMaxBoost);
    }
}
