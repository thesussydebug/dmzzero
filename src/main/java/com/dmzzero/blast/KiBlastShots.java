package com.dmzzero.blast;

import com.dmzzero.DMZZero;
import com.dmzzero.ZeroConfig;
import com.dragonminez.common.init.entities.ki.AbstractKiProjectile;
import com.dragonminez.common.init.entities.ki.KiBlastEntity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeConfigSpec.DoubleValue;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID)
public final class KiBlastShots {
    private static final double[] SIDES = {0, 180};
    private static final double LEAN = 45;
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
        if (KiBlastTargets.holds(player, ball)) return true;
        BlastShot shot = WANTED.getOrDefault(player.getUUID(), BlastShot.BALL);
        if (shot == BlastShot.LASER && ZeroConfig.SERVER.kiBlastLaser.get()) return level.addFreshEntity(KiBlastLaser.laser(player, ball));
        if (shot == BlastShot.SPREAD && ZeroConfig.SERVER.kiBlastSpread.get() && ball instanceof KiBlastEntity) return spread(level, player, ball);
        return level.addFreshEntity(ball);
    }

    private static boolean spread(Level level, ServerPlayer player, AbstractKiProjectile ball) {
        ball.setKiDamage((float) (ball.getKiDamage() * ZeroConfig.SERVER.kiBlastSpreadDamage.get()));
        double roll = level.random.nextDouble() * 360;
        for (double side : SIDES) level.addFreshEntity(beside(level, player, ball, roll + side + Mth.nextDouble(level.random, -LEAN, LEAN)));
        pace(ball);
        spreads++;
        return level.addFreshEntity(ball);
    }

    private static KiBlastEntity beside(Level level, ServerPlayer player, AbstractKiProjectile middle, double roll) {
        KiBlastEntity ball = new KiBlastEntity(level, player);
        ball.setup(player, middle.getKiDamage(), middle.getSize(), middle.getKiSpeed(), middle.getColor(), middle.getColorBorder(), middle.getColorOutline());
        ball.setKiType(middle.getKiType());
        ball.setMaxLife(middle.getMaxLife());
        ball.setPos(middle.getX(), middle.getY(), middle.getZ());
        ball.fireHability(ball.getMaxLife());
        double angle = random(level, ZeroConfig.SERVER.kiBlastSpreadMin, ZeroConfig.SERVER.kiBlastSpreadMax);
        Vec3 aimed = ball.getDeltaMovement(), turned = ChargeMath.turned(aimed, angle, roll);
        ball.shoot(turned.x, turned.y, turned.z, (float) aimed.length(), 0f);
        pace(ball);
        return ball;
    }

    private static void pace(AbstractKiProjectile ball) {
        double by = random(ball.level(), ZeroConfig.SERVER.kiBlastSpreadSlowest, ZeroConfig.SERVER.kiBlastSpreadFastest);
        ball.setKiSpeed((float) (ball.getKiSpeed() * by));
        ball.setDeltaMovement(ball.getDeltaMovement().scale(by));
    }

    private static double random(Level level, DoubleValue one, DoubleValue other) {
        return ChargeMath.between(one.get(), other.get(), level.random.nextDouble());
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
