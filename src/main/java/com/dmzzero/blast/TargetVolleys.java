package com.dmzzero.blast;

import com.dmzzero.DMZZero;
import com.dmzzero.ZeroConfig;
import com.dragonminez.common.init.entities.ki.KiBlastEntity;
import com.dragonminez.common.network.NetworkHandler;
import com.dragonminez.common.network.S2C.TriggerAnimationS2C;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;

@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID)
public final class TargetVolleys {
    private static final int GAP_TICKS = 3;
    private static final int SPARE_LIFE = 40;
    private static final double HAND_SIDE = 0.35;
    private static final double HAND_DROP = 0.4;
    private static final double NEAR_ENOUGH = 0.3;
    private static final double OFF_COURSE = 0.01;
    private static final int RIGHT_HAND = 0;
    private static final int ARM_DOWN = 1;
    private static final int LEFT_HAND = 2;
    private static final List<Volley> VOLLEYS = new ArrayList<>();
    private static int fired;
    private static float lastDamage;

    private TargetVolleys() {
    }

    private record Shot(KiBlastEntity ball, Vec3 spot, long landsAt) {
        boolean over(long now) {
            return ball.isRemoved() || now > landsAt + SPARE_LIFE;
        }
    }

    private static final class Volley {
        final ServerPlayer player;
        final KiBlastEntity model;
        final List<Vec3> waiting;
        final List<Shot> flying = new ArrayList<>();
        final long since;
        int shot;
        boolean armUp;

        Volley(ServerPlayer player, KiBlastEntity model, List<Vec3> spots, long since) {
            this.player = player;
            this.model = model;
            this.waiting = new ArrayList<>(spots);
            this.since = since;
        }

        List<Vec3> spots() {
            List<Vec3> all = new ArrayList<>(waiting);
            flying.forEach(s -> all.add(s.spot));
            return all;
        }
    }

    static void launch(ServerPlayer player, KiBlastEntity model, List<Vec3> spots) {
        VOLLEYS.add(new Volley(player, model, spots, player.server.getTickCount()));
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || VOLLEYS.isEmpty()) return;
        long now = event.getServer().getTickCount();
        VOLLEYS.removeIf(v -> !step(v, now));
    }

    private static boolean step(Volley v, long now) {
        if (KiBlastTargets.gone(v.player, v.model)) v.waiting.clear();
        if (TargetMath.due(v.since, now, v.shot, GAP_TICKS)) {
            if (!v.waiting.isEmpty()) fire(v, now);
            else if (v.armUp) rest(v);
        }
        v.flying.removeIf(s -> s.over(now));
        v.flying.forEach(s -> guide(v, s, now));
        TargetRings.keep((ServerLevel) v.model.level(), v.spots(), v.model.getColor(), now);
        return !v.waiting.isEmpty() || !v.flying.isEmpty();
    }

    private static void fire(Volley v, long now) {
        Vec3 spot = v.waiting.remove(0);
        boolean left = v.shot++ % 2 == 1;
        int ticks = TargetMath.ticks(ZeroConfig.SERVER.kiBlastTargetFlight.get());
        Vec3 from = from(v.player, spot, left);
        KiBlastEntity model = v.model;
        KiBlastEntity ball = new KiBlastEntity(model.level(), v.player);
        float speed = (float) TargetMath.speed(from.distanceTo(spot), ticks);
        lastDamage = (float) (model.getKiDamage() * ZeroConfig.SERVER.kiBlastTargetDamage.get());
        ball.setup(v.player, lastDamage, model.getSize(), speed, model.getColor(), model.getColorBorder(), model.getColorOutline());
        ball.setKiType(model.getKiType());
        ball.setPos(from);
        ball.fireHability(ticks + SPARE_LIFE);
        head(ball, spot.subtract(from), speed);
        model.level().addFreshEntity(ball);
        v.flying.add(new Shot(ball, spot, now + ticks));
        fired++;
        arm(v.player, left ? LEFT_HAND : RIGHT_HAND);
        v.armUp = true;
    }

    private static void rest(Volley v) {
        v.armUp = false;
        if (!KiBlastTargets.holding(v.player)) lowerArm(v.player);
    }

    static void lowerArm(ServerPlayer player) {
        arm(player, ARM_DOWN);
    }

    private static Vec3 from(ServerPlayer player, Vec3 spot, boolean left) {
        Vec3 eye = player.getEyePosition();
        Vec3 side = Vec3.directionFromRotation(0f, player.getYRot() + 90f).scale(left ? -HAND_SIDE : HAND_SIDE);
        Vec3 hand = eye.add(side).subtract(0, HAND_DROP, 0);
        HitResult hit = player.level().clip(new ClipContext(hand, spot, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        boolean clear = hit.getType() == HitResult.Type.MISS || hit.getLocation().closerThan(spot, NEAR_ENOUGH);
        return clear ? hand : eye;
    }

    private static void guide(Volley v, Shot s, long now) {
        if (s.ball.getOwner() != v.player) return;
        long left = s.landsAt - now;
        Vec3 way = s.spot.subtract(s.ball.position()), motion = s.ball.getDeltaMovement();
        if (left <= 0) {
            head(s.ball, motion, Math.max((float) motion.length(), v.model.getKiSpeed()));
            return;
        }
        Vec3 needed = way.scale(1.0 / left);
        if (!needed.closerThan(motion, OFF_COURSE)) head(s.ball, needed, (float) needed.length());
    }

    private static void head(KiBlastEntity ball, Vec3 way, float speed) {
        ball.shoot(way.x, way.y, way.z, speed, 0f);
        ball.hasImpulse = true;
    }

    private static void arm(ServerPlayer player, int pose) {
        NetworkHandler.sendToTrackingEntityAndSelf(new TriggerAnimationS2C(player.getUUID(), TriggerAnimationS2C.AnimationType.KI_BLAST_SHOT, pose, player.getId()), player);
    }

    public static int fired() {
        return fired;
    }

    public static float lastDamage() {
        return lastDamage;
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        VOLLEYS.clear();
    }
}
