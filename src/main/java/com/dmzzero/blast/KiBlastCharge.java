package com.dmzzero.blast;

import com.dmzzero.DMZZero;
import com.dmzzero.ZeroConfig;
import com.dmzzero.beam.CombinedBeams;
import com.dmzzero.charge.OverchargeSpend;
import com.dmzzero.scouter.ScouterReadings;
import com.dragonminez.common.combat.logic.player.TargetHelper;
import com.dragonminez.common.init.MainEffects;
import com.dragonminez.common.init.MainSounds;
import com.dragonminez.common.init.entities.ki.AbstractKiProjectile;
import com.dragonminez.common.init.entities.ki.KiBlastEntity;
import com.dragonminez.common.network.StatsDeltaSync;
import com.dragonminez.common.stats.StatsCapability;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.stats.StatsProvider;
import net.minecraft.SharedConstants;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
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
public final class KiBlastCharge {
    private static final int ASK_TICKS = 10;
    private static final double HAND_REACH = 1.1;
    private static final double HAND_DROP = 0.35;
    private static final float HAND_RISE = 0.35f;
    private static final int HELD_LIFE = 99999;
    private static final int HELD_CAST_TIME = 1;
    private static final double JOINED_REACH = 6.0;
    private static final Map<UUID, Charge> CHARGES = new HashMap<>();
    private static int launched;
    private static int joins;
    private static float lastDamageShare;
    private static float lastDamage;
    private static float lastKiTaken;

    private KiBlastCharge() {
    }

    private static final class Charge {
        final ServerPlayer player;
        final long asked;
        KiBlastEntity ball;
        int life;
        long since;
        float damage;
        float size;
        float share;
        float kiTaken;
        boolean released;
        boolean done;
        long doneAt;
        Charge partner;
        boolean follows;

        Charge(ServerPlayer player, long asked) {
            this.player = player;
            this.asked = asked;
        }

        boolean leads() {
            return partner == null || !follows;
        }
    }

    public static void start(ServerPlayer player) {
        if (!ZeroConfig.SERVER.kiBlastCharged.get() || !player.isAlive() || player.isSpectator()) return;
        Charge old = CHARGES.get(player.getUUID());
        if (old != null && old.ball != null) return;
        CHARGES.put(player.getUUID(), new Charge(player, player.server.getTickCount()));
    }

    public static void release(ServerPlayer player) {
        Charge c = CHARGES.get(player.getUUID());
        if (c != null) c.released = true;
    }

    static boolean holds(ServerPlayer player, AbstractKiProjectile shot) {
        Charge c = CHARGES.get(player.getUUID());
        long now = player.server.getTickCount();
        if (!(shot instanceof KiBlastEntity ball) || c == null || c.player != player || c.ball != null || now - c.asked > ASK_TICKS) return false;
        c.ball = ball;
        c.life = ball.getMaxLife();
        c.since = now;
        c.damage = ball.getKiDamage();
        c.size = ball.getSize();
        ball.setMaxLife(HELD_LIFE);
        ball.setCastTime(HELD_CAST_TIME);
        atHand(ball, ball.getSize());
        ball.setPos(hand(player, ball.getSize()));
        ball.setDeltaMovement(Vec3.ZERO);
        return true;
    }

    private static void atHand(KiBlastEntity ball, float size) {
        ball.setCastOffsets(0f, HAND_RISE, (float) HAND_REACH + size / 2);
    }

    private static int maxTicks() {
        return ZeroConfig.SERVER.kiBlastChargeSeconds.get() * SharedConstants.TICKS_PER_SECOND;
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || CHARGES.isEmpty()) return;
        long now = event.getServer().getTickCount();
        CHARGES.values().removeIf(c -> c.ball == null && now - c.asked > ASK_TICKS);
        List<Charge> held = new ArrayList<>();
        for (Charge c : CHARGES.values()) if (c.ball != null) held.add(c);
        for (Charge c : held) if (present(c) && gone(c)) drop(c);
        for (Charge c : held) if (present(c) && !c.done) grow(c, now);
        if (ZeroConfig.SERVER.kiBlastChargeJoin.get()) joinTouching(held);
        for (Charge c : held) if (present(c) && c.leads()) keepUp(c);
        for (Charge c : held) if (present(c) && !c.done) ScouterReadings.ball(c.player, c.share);
    }

    private static boolean present(Charge c) {
        return CHARGES.get(c.player.getUUID()) == c;
    }

    private static boolean gone(Charge c) {
        ServerPlayer p = c.player;
        return !p.isAlive() || p.isRemoved() || p.hasDisconnected() || c.ball.isRemoved() || p.level() != c.ball.level();
    }

    private static void drop(Charge c) {
        CHARGES.remove(c.player.getUUID());
        Charge partner = c.partner;
        if (partner == null) {
            c.ball.discard();
        } else if (c.leads()) {
            CHARGES.remove(partner.player.getUUID());
            c.ball.discard();
        } else {
            partner.partner = null;
        }
    }

    private static void grow(Charge c, long now) {
        float share = ChargeMath.share(now - c.since, maxTicks());
        c.share = share;
        if (c.released || share >= 1f || c.player.hasEffect(MainEffects.STUN.get()) || !pay(c)) {
            c.done = true;
            c.doneAt = now;
        }
    }

    private static boolean pay(Charge c) {
        if (c.player.isCreative()) return true;
        StatsData data = StatsProvider.get(StatsCapability.INSTANCE, c.player).orElse(null);
        if (data == null) return false;
        float cost = ChargeMath.kiPerTick(data.getMaxEnergy(), ZeroConfig.SERVER.kiBlastChargeKi.get());
        float ki = data.getResources().getCurrentEnergy();
        if (ki < cost) return false;
        data.getResources().setCurrentEnergy(ki - cost);
        c.kiTaken += cost;
        StatsDeltaSync.markDirty(c.player);
        return true;
    }

    private static void joinTouching(List<Charge> held) {
        for (int i = 0; i < held.size(); i++) {
            Charge a = held.get(i);
            for (int j = i + 1; j < held.size() && free(a); j++) {
                Charge b = held.get(j);
                if (free(b) && touching(a.ball, b.ball) && allies(a.player, b.player)) {
                    join(a.since <= b.since ? a : b, a.since <= b.since ? b : a);
                }
            }
        }
    }

    private static boolean touching(AbstractKiProjectile a, AbstractKiProjectile b) {
        return a.level() == b.level() && a.position().distanceTo(b.position()) <= (a.getSize() + b.getSize()) / 2;
    }

    private static boolean free(Charge c) {
        return present(c) && !c.done && c.partner == null;
    }

    private static boolean allies(ServerPlayer a, ServerPlayer b) {
        return a != b && TargetHelper.areFriendlyPlayers(a, b) && TargetHelper.areFriendlyPlayers(b, a);
    }

    private static void join(Charge first, Charge second) {
        second.ball.discard();
        second.ball = first.ball;
        first.partner = second;
        second.partner = first;
        second.follows = true;
        joins++;
        announce((ServerLevel) first.ball.level(), first.ball.position(), first.player, second.player);
    }

    private static void announce(ServerLevel level, Vec3 at, ServerPlayer first, ServerPlayer second) {
        level.sendParticles(ParticleTypes.FLASH, at.x, at.y, at.z, 1, 0, 0, 0, 0);
        level.playSound(null, at.x, at.y, at.z, MainSounds.KI_EXPLOSION_IMPACT.get(), SoundSource.PLAYERS, 0.6f, 1.4f);
        Component line = Component.translatableWithFallback("message.dmzzero.blast.joined", "%s combine their ki blasts!",
                CombinedBeams.listNames(List.of(first.getName().getString(), second.getName().getString())));
        double range = ZeroConfig.SERVER.newsRange.get();
        for (ServerPlayer p : level.players()) {
            if (p.distanceToSqr(at) <= range * range) p.displayClientMessage(line, true);
        }
    }

    private static void keepUp(Charge lead) {
        Charge partner = lead.partner;
        if (partner != null && hand(lead.player, lead.ball.getSize()).distanceTo(hand(partner.player, lead.ball.getSize())) > JOINED_REACH) {
            CHARGES.remove(partner.player.getUUID());
            lead.partner = null;
            partner = null;
        }
        if (lead.done && (partner == null || partner.done)) {
            launch(lead, partner);
            return;
        }
        double sizeAtFull = ZeroConfig.SERVER.kiBlastChargeSize.get();
        float size = ChargeMath.grown(lead.size, lead.share, sizeAtFull);
        if (partner != null) size += ChargeMath.grown(partner.size, partner.share, sizeAtFull);
        lead.ball.setSize(size);
        atHand(lead.ball, size);
    }

    private static Vec3 hand(ServerPlayer player, float ballSize) {
        Vec3 look = player.getLookAngle();
        return player.getEyePosition().add(look.scale(HAND_REACH + ballSize)).subtract(0, HAND_DROP, 0);
    }

    private static void launch(Charge lead, Charge partner) {
        CHARGES.remove(lead.player.getUUID());
        double damageAtFull = ZeroConfig.SERVER.kiBlastChargeDamage.get();
        float damage = part(lead, damageAtFull);
        Charge thrower = lead;
        if (partner != null) {
            CHARGES.remove(partner.player.getUUID());
            damage += part(partner, damageAtFull);
            if (partner.doneAt > lead.doneAt) thrower = partner;
        }
        KiBlastEntity ball = lead.ball;
        ball.setKiDamage(damage);
        ball.setMaxLife(ball.tickCount + lead.life);
        ball.fireHability(lead.life);
        if (thrower != lead) {
            Vec3 look = thrower.player.getLookAngle();
            ball.shoot(look.x, look.y, look.z, ball.getKiSpeed(), 0f);
        }
        ServerPlayer p = thrower.player;
        p.level().playSound(null, p.getX(), p.getY(), p.getZ(), MainSounds.KIBLAST_ATTACK.get(), SoundSource.PLAYERS, 1f, 1.1f - 0.4f * thrower.share);
        lastDamageShare = lead.share;
        lastDamage = damage;
        lastKiTaken = lead.kiTaken;
        launched++;
    }

    private static float part(Charge c, double damageAtFull) {
        return ChargeMath.grown(c.damage, c.share, damageAtFull) * (1f + OverchargeSpend.spendCharged(c.player));
    }

    public static int launched() {
        return launched;
    }

    public static int joins() {
        return joins;
    }

    public static float lastShare() {
        return lastDamageShare;
    }

    public static float lastDamage() {
        return lastDamage;
    }

    public static float lastKiTaken() {
        return lastKiTaken;
    }

    public static boolean charging(ServerPlayer player) {
        Charge c = CHARGES.get(player.getUUID());
        return c != null && c.ball != null;
    }

    public static AbstractKiProjectile ball(ServerPlayer player) {
        Charge c = CHARGES.get(player.getUUID());
        return c == null ? null : c.ball;
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        Charge c = CHARGES.get(event.getEntity().getUUID());
        if (c == null) return;
        if (c.ball == null) CHARGES.remove(c.player.getUUID());
        else drop(c);
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        CHARGES.clear();
    }
}
