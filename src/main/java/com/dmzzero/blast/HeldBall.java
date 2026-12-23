package com.dmzzero.blast;

import com.dragonminez.common.init.entities.ki.KiBlastEntity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

final class HeldBall {
    private static final double REACH = 1.1;
    private static final double DROP = 0.35;
    private static final float RISE = 0.35f;
    private static final int LIFE = 99999;
    private static final int CAST_TIME = 1;

    private HeldBall() {
    }

    static void hold(KiBlastEntity ball, ServerPlayer player) {
        ball.setMaxLife(LIFE);
        ball.setCastTime(CAST_TIME);
        atHand(ball, ball.getSize());
        ball.setPos(hand(player, ball.getSize()));
        ball.setDeltaMovement(Vec3.ZERO);
    }

    static void atHand(KiBlastEntity ball, float size) {
        ball.setCastOffsets(0f, RISE, (float) REACH + size / 2);
    }

    static Vec3 hand(ServerPlayer player, float ballSize) {
        Vec3 look = player.getLookAngle();
        return player.getEyePosition().add(look.scale(REACH + ballSize)).subtract(0, DROP, 0);
    }
}
