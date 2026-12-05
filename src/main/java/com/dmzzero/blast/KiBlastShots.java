package com.dmzzero.blast;

import com.dmzzero.DMZZero;
import com.dmzzero.ZeroConfig;
import com.dragonminez.common.init.entities.ki.AbstractKiProjectile;
import com.dragonminez.common.init.entities.ki.KiBlastEntity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID)
public final class KiBlastShots {
    private static final int SPREAD_BALLS = 3;
    private static final Map<UUID, BlastShot> WANTED = new HashMap<>();
    private static int spreads;

    private KiBlastShots() {
    }

    public static void want(ServerPlayer player, BlastShot shot) {
        if (shot == BlastShot.BALL) WANTED.remove(player.getUUID());
        else WANTED.put(player.getUUID(), shot);
    }

    public static boolean spawn(Level level, ServerPlayer player, Entity blast) {
        if (!(blast instanceof AbstractKiProjectile ball)) return level.addFreshEntity(blast);
        if (KiBlastCharge.holds(player, ball)) return level.addFreshEntity(ball);
        BlastShot shot = WANTED.getOrDefault(player.getUUID(), BlastShot.BALL);
        if (shot == BlastShot.LASER && ZeroConfig.SERVER.kiBlastLaser.get()) return level.addFreshEntity(KiBlastLaser.laser(player, ball));
        if (shot == BlastShot.SPREAD && ZeroConfig.SERVER.kiBlastSpread.get() && ball instanceof KiBlastEntity) return spread(level, player, ball);
        return level.addFreshEntity(ball);
    }

    private static boolean spread(Level level, ServerPlayer player, AbstractKiProjectile ball) {
        float damage = (float) (ball.getKiDamage() * ZeroConfig.SERVER.kiBlastSpreadDamage.get());
        ball.setKiDamage(damage);
        boolean added = level.addFreshEntity(ball);
        for (double angle : ChargeMath.spreadAngles(SPREAD_BALLS, ZeroConfig.SERVER.kiBlastSpreadAngle.get())) {
            if (angle == 0) continue;
            KiBlastEntity side = new KiBlastEntity(level, player);
            side.setup(player, damage, ball.getSize(), ball.getKiSpeed(), ball.getColor(), ball.getColorBorder(), ball.getColorOutline());
            side.setKiType(ball.getKiType());
            side.setMaxLife(ball.getMaxLife());
            side.setPos(ball.getX(), ball.getY(), ball.getZ());
            side.fireHability(side.getMaxLife());
            Vec3 aimed = side.getDeltaMovement();
            Vec3 turned = aimed.yRot((float) Math.toRadians(angle));
            side.shoot(turned.x, turned.y, turned.z, (float) aimed.length(), 0f);
            level.addFreshEntity(side);
        }
        spreads++;
        return added;
    }

    public static int spreads() {
        return spreads;
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        WANTED.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        WANTED.clear();
    }
}
