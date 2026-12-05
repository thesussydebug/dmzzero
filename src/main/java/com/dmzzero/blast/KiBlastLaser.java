package com.dmzzero.blast;

import com.dmzzero.mixin.KiProjectileAccess;
import com.dragonminez.common.init.entities.ki.AbstractKiProjectile;
import com.dragonminez.common.init.entities.ki.KiLaserEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;

public final class KiBlastLaser {
    private static final int FIRE_TICKS = 10;
    private static final float SPEED = 8f;
    private static final String TAG = "dmzzero.blast_laser";

    private KiBlastLaser() {
    }

    static Entity laser(ServerPlayer player, AbstractKiProjectile ball) {
        KiLaserEntity laser = new KiLaserEntity(player.level(), player);
        laser.setupKiLaserPlayer(player, ball.getKiDamage(), SPEED, ball.getColor(), ball.getColorBorder(), ball.getColorOutline(), ball.getSize());
        laser.setKiType(AbstractKiProjectile.KiType.LASER);
        laser.addTag(TAG);
        laser.fireHability(FIRE_TICKS);
        return laser;
    }

    public static boolean swapped(Entity laser) {
        return laser.getTags().contains(TAG);
    }

    public static double reach(KiLaserEntity laser, double reach) {
        if (!swapped(laser)) return reach;
        Vec3 from = laser.position();
        Vec3 dir = Vec3.directionFromRotation(laser.getFixedPitch(), laser.getFixedYaw());
        return LaserReach.inLoadedChunks(from.x, from.z, dir.x, dir.z, reach, laser.level()::hasChunk);
    }

    public static void burst(KiLaserEntity laser, Vec3 at, float radius) {
        ((KiProjectileAccess) laser).dmzzero$carveKiSphere(BlockPos.containing(at), radius, Block.UPDATE_CLIENTS);
        if (laser.level() instanceof ServerLevel level) level.sendParticles(ParticleTypes.EXPLOSION, at.x, at.y, at.z, 1, 0, 0, 0, 0);
    }

}
