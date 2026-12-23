package com.dmzzero.blast;

import com.dmzzero.DMZZero;
import com.dmzzero.ZeroConfig;
import com.dragonminez.common.init.MainEffects;
import com.dragonminez.common.init.MainSounds;
import com.dragonminez.common.init.entities.ki.AbstractKiProjectile;
import com.dragonminez.common.init.entities.ki.KiBlastEntity;
import com.dragonminez.common.network.StatsDeltaSync;
import com.dragonminez.common.stats.StatsCapability;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.stats.StatsProvider;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID)
public final class KiBlastTargets {
    private static final int ASK_TICKS = 10;
    private static final int WAIT_TICKS = 5 * SharedConstants.TICKS_PER_SECOND;
    private static final Map<UUID, Held> HELD = new HashMap<>();
    private static int holds;
    private static int lastTargets;
    private static float lastKiTaken;

    private KiBlastTargets() {
    }

    private static final class Held {
        final ServerPlayer player;
        final long asked;
        final List<Vec3> targets = new ArrayList<>();
        KiBlastEntity ball;
        int life;
        long nextAt;
        long lastPlaced;
        float kiTaken;
        boolean released;

        Held(ServerPlayer player, long asked) {
            this.player = player;
            this.asked = asked;
        }
    }

    public static void start(ServerPlayer player) {
        if (!ZeroConfig.SERVER.kiBlastTargets.get() || !player.isAlive() || player.isSpectator()) return;
        Held old = HELD.get(player.getUUID());
        if (old != null && old.ball != null) return;
        HELD.put(player.getUUID(), new Held(player, player.server.getTickCount()));
    }

    public static void release(ServerPlayer player) {
        Held h = HELD.get(player.getUUID());
        if (h != null) h.released = true;
    }

    static boolean holds(ServerPlayer player, AbstractKiProjectile shot) {
        Held h = HELD.get(player.getUUID());
        long now = player.server.getTickCount();
        if (!(shot instanceof KiBlastEntity ball) || h == null || h.player != player || h.ball != null || now - h.asked > ASK_TICKS) return false;
        h.ball = ball;
        h.life = ball.getMaxLife();
        h.nextAt = now;
        h.lastPlaced = now;
        return true;
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || HELD.isEmpty()) return;
        long now = event.getServer().getTickCount();
        HELD.values().removeIf(h -> h.ball == null && now - h.asked > ASK_TICKS);
        for (Held h : List.copyOf(HELD.values())) {
            if (h.ball == null) continue;
            if (gone(h.player, h.ball)) HELD.remove(h.player.getUUID());
            else hold(h, now);
        }
    }

    static boolean gone(ServerPlayer p, KiBlastEntity ball) {
        return !p.isAlive() || p.isRemoved() || p.hasDisconnected() || p.level() != ball.level();
    }

    private static void hold(Held h, long now) {
        if (h.released || now - h.lastPlaced > WAIT_TICKS || h.player.hasEffect(MainEffects.STUN.get())) {
            letGo(h);
            return;
        }
        if (now >= h.nextAt) place(h, now);
        TargetRings.keep(h.player.serverLevel(), h.targets, h.ball.getColor(), now);
    }

    private static void place(Held h, long now) {
        if (h.targets.size() >= ZeroConfig.SERVER.kiBlastTargetsMax.get()) return;
        Vec3 spot = ground(h.player);
        if (spot == null || !pay(h)) return;
        h.targets.add(spot);
        h.lastPlaced = now;
        h.nextAt = now + TargetMath.ticks(ZeroConfig.SERVER.kiBlastTargetSeconds.get());
        ServerPlayer p = h.player;
        ServerLevel level = p.serverLevel();
        level.playSound(null, p.getX(), p.getY(), p.getZ(), MainSounds.LOCKON.get(), SoundSource.PLAYERS, 0.8f, 0.8f + 0.1f * h.targets.size());
        TargetRings.place(level, spot, h.ball.getColor());
    }

    private static Vec3 ground(ServerPlayer player) {
        Vec3 eye = player.getEyePosition();
        Vec3 end = eye.add(player.getLookAngle().scale(reach(player)));
        BlockHitResult hit = player.level().clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        if (hit.getType() != HitResult.Type.BLOCK || hit.getDirection() != Direction.UP) return null;
        BlockPos pos = hit.getBlockPos();
        return player.serverLevel().isPositionEntityTicking(pos) ? hit.getLocation() : null;
    }

    private static double reach(ServerPlayer player) {
        PlayerList players = player.server.getPlayerList();
        int loaded = SectionPos.sectionToBlockCoord(Math.min(players.getViewDistance(), players.getSimulationDistance()));
        return Math.min(ZeroConfig.SERVER.kiBlastTargetReach.get(), loaded);
    }

    private static boolean pay(Held h) {
        if (h.player.isCreative()) return true;
        StatsData data = StatsProvider.get(StatsCapability.INSTANCE, h.player).orElse(null);
        if (data == null) return false;
        float cost = TargetMath.kiFor(h.targets.size(), data.getMaxEnergy(), ZeroConfig.SERVER.kiBlastTargetKi.get());
        if (cost <= 0) return true;
        float ki = data.getResources().getCurrentEnergy();
        if (ki < cost) return false;
        data.getResources().setCurrentEnergy(ki - cost);
        h.kiTaken += cost;
        StatsDeltaSync.markDirty(h.player);
        return true;
    }

    private static void letGo(Held h) {
        HELD.remove(h.player.getUUID());
        holds++;
        lastTargets = h.targets.size();
        lastKiTaken = h.kiTaken;
        if (h.targets.isEmpty()) throwPlain(h);
        else TargetVolleys.launch(h.player, h.ball, h.targets);
    }

    private static void throwPlain(Held h) {
        h.ball.setPos(HeldBall.hand(h.player, h.ball.getSize()));
        h.ball.fireHability(h.life);
        h.player.serverLevel().addFreshEntity(h.ball);
        TargetVolleys.lowerArm(h.player);
    }

    public static boolean holding(ServerPlayer player) {
        Held h = HELD.get(player.getUUID());
        return h != null && h.ball != null;
    }

    public static int targets(ServerPlayer player) {
        Held h = HELD.get(player.getUUID());
        return h == null ? 0 : h.targets.size();
    }

    public static List<Vec3> spots(ServerPlayer player) {
        Held h = HELD.get(player.getUUID());
        return h == null ? List.of() : List.copyOf(h.targets);
    }

    public static int holds() {
        return holds;
    }

    public static int lastTargets() {
        return lastTargets;
    }

    public static float lastKiTaken() {
        return lastKiTaken;
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        HELD.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        HELD.clear();
    }
}
