package com.dmzzero.kishare;

import com.dmzzero.DMZZero;
import com.dmzzero.ZeroConfig;
import com.dmzzero.charge.ChargeCancel;
import com.dmzzero.charge.KiOvercharge;
import com.dmzzero.duel.Countdown;
import com.dmzzero.duel.Duels;
import com.dmzzero.sense.KnownKi;
import com.dmzzero.status.TickCost;
import com.dragonminez.common.init.MainEffects;
import com.dragonminez.common.init.MainSounds;
import com.dragonminez.common.init.entities.ki.KiBlastEntity;
import com.dragonminez.common.network.NetworkHandler;
import com.dragonminez.common.network.S2C.StatsSyncS2C;
import com.dragonminez.common.stats.StatsCapability;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.stats.StatsProvider;
import com.dragonminez.server.events.players.KiShareService;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID)
public final class KiToss {
    private static final int COST = TickCost.id("ki.toss", () -> KiToss.FLIGHTS.size());
    private static final double RANGE_SLACK = 2.0;
    private static final double CATCH_HEIGHT_SHARE = 0.6;
    private static final double HAND_REACH = 0.8;
    private static final double HAND_DROP = 0.3;
    private static final double THROW_SPEED = 0.6;
    private static final double THROW_LIFT = 0.15;
    private static final int PALE_BLUE_KI = 0x7FD4FF;
    private static final long TICKS_PER_SECOND = 20L;
    private static final List<Flight> FLIGHTS = new ArrayList<>();
    private static final TossMath.Cooldowns COOLDOWNS = new TossMath.Cooldowns();
    private static int thrown;
    private static int caught;
    private static String lastCatch = "";
    private static float lastCharge;
    private static int requests;
    private static String lastRequest = "";

    private static final class Flight {
        final ServerLevel level;
        final ServerPlayer thrower;
        final ServerPlayer target;
        final TossMath.Orb orb;
        final float amount;
        final DustParticleOptions dust;
        int age;

        Flight(ServerLevel level, ServerPlayer thrower, ServerPlayer target, TossMath.Orb orb, float amount, int color) {
            this.level = level;
            this.thrower = thrower;
            this.target = target;
            this.orb = orb;
            this.amount = amount;
            float[] rgb = StreamMath.rgb(color);
            this.dust = new DustParticleOptions(new Vector3f(rgb[0], rgb[1], rgb[2]), 1.8f);
        }
    }

    private KiToss() {
    }

    public static String request(ServerPlayer thrower, int targetId) {
        requests++;
        Entity e = thrower.level().getEntity(targetId);
        lastRequest = e instanceof ServerPlayer target ? route(thrower, target) : "no_target";
        return lastRequest;
    }

    public static String route(ServerPlayer thrower, ServerPlayer target) {
        if (target == thrower) return "no_target";
        return SenzuToss.wantsToss(thrower) ? SenzuToss.toss(thrower, target) : toss(thrower, target);
    }

    public static String toss(ServerPlayer thrower, ServerPlayer target) {
        if (!ZeroConfig.SERVER.toss.get()) return "disabled";
        StatsData data = stats(thrower);
        StatsData targetData = stats(target);
        if (data == null || targetData == null || !targetData.getStatus().isHasCreatedCharacter() || !target.isAlive() || target.isSpectator()) return "no_target";
        if (!canThrow(thrower, data)) {
            tell(thrower, Component.translatableWithFallback("message.dmzzero.toss.cannot", "You can't throw ki right now."));
            return "cannot";
        }
        if (tellIfKeptApart(thrower, target)) return "kept_apart";
        if (tellIfTooFar(thrower, target)) return "too_far";
        long now = thrower.server.getTickCount();
        long wait = COOLDOWNS.remaining(thrower.getUUID(), now);
        if (wait > 0) {
            tell(thrower, Component.translatableWithFallback("message.dmzzero.toss.cooldown", "Ki toss ready in %ss.", Countdown.secondsLeft(wait)));
            return "cooldown";
        }
        float current = data.getResources().getCurrentEnergy();
        float amount = TossMath.amount(data.getMaxEnergy(), current, ZeroConfig.SERVER.tossShare.get());
        if (amount <= 0) {
            tell(thrower, Component.translatableWithFallback("message.dmzzero.toss.no_ki", "No ki left to throw."));
            return "no_ki";
        }
        if (!thrower.isCreative()) data.getResources().setCurrentEnergy(current - amount);
        sync(thrower);
        COOLDOWNS.start(thrower.getUUID(), now, ZeroConfig.SERVER.tossCooldown.get() * TICKS_PER_SECOND);
        launch(thrower, target, data, amount);
        thrown++;
        return "ok";
    }

    private static void launch(ServerPlayer thrower, ServerPlayer target, StatsData data, float amount) {
        Vec3 look = thrower.getViewVector(1f);
        Vec3 hand = thrower.getEyePosition().add(look.scale(HAND_REACH)).add(0, -HAND_DROP, 0);
        TossMath.Orb orb = new TossMath.Orb(hand.x, hand.y, hand.z, look.x * THROW_SPEED, look.y * THROW_SPEED + THROW_LIFT, look.z * THROW_SPEED);
        int color = StreamMath.hex(data.getCharacter().getActiveAuraColor(), PALE_BLUE_KI);
        FLIGHTS.add(new Flight(thrower.serverLevel(), thrower, target, orb, amount, color));
        thrower.serverLevel().playSound(null, hand.x, hand.y, hand.z, MainSounds.KIBLAST_ATTACK.get(), SoundSource.PLAYERS, 0.5f, 1.5f);
    }

    static boolean tellIfTooFar(ServerPlayer thrower, ServerPlayer target) {
        boolean tooFar = thrower.level() != target.level() || thrower.distanceTo(target) > ZeroConfig.SERVER.tossRange.get() + RANGE_SLACK
                || !thrower.hasLineOfSight(target);
        if (tooFar) {
            tell(thrower, Component.translatableWithFallback("message.dmzzero.toss.too_far", "%s is too far to catch it.",
                    target.getGameProfile().getName()));
        }
        return tooFar;
    }

    static boolean tellIfKeptApart(ServerPlayer thrower, ServerPlayer target) {
        boolean apart = Duels.keptApart(thrower, target);
        if (apart) tell(thrower, Duels.apartLine(thrower, target));
        return apart;
    }

    static Vec3 catchPoint(ServerPlayer target) {
        return target.position().add(0, target.getBbHeight() * CATCH_HEIGHT_SHARE, 0);
    }

    private static void tell(ServerPlayer player, MutableComponent line) {
        player.displayClientMessage(line.withStyle(ChatFormatting.GRAY), true);
    }

    static boolean canThrow(ServerPlayer player, StatsData data) {
        if (!player.isAlive() || player.isSpectator() || !data.getStatus().isHasCreatedCharacter()) return false;
        if (player.hasEffect(MainEffects.STUN.get()) || KiShareService.isDonating(player)) return false;
        var s = data.getStatus();
        return !s.isKnockedDown() && !s.isStrikeLocked() && !s.isMatchFrozen() && !s.isInGodRitual();
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        long start = TickCost.start();
        serverTick(event);
        TickCost.add(COST, start);
    }

    private static void serverTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || FLIGHTS.isEmpty()) return;
        tick();
    }

    public static void tick() {
        for (Iterator<Flight> it = FLIGHTS.iterator(); it.hasNext(); ) {
            if (flyOn(it.next())) it.remove();
        }
    }

    private static boolean flyOn(Flight f) {
        f.age++;
        if (f.target.isRemoved() || !f.target.isAlive() || f.target.level() != f.level || Duels.keptApart(f.thrower, f.target)) {
            fizzle(f);
            return true;
        }
        Vec3 aim = catchPoint(f.target);
        f.orb.step(aim.x, aim.y, aim.z, TossMath.SPEED);
        f.level.sendParticles(f.dust, f.orb.x, f.orb.y, f.orb.z, 5, 0.07, 0.07, 0.07, 0);
        if (f.age % 2 == 0) f.level.sendParticles(ParticleTypes.END_ROD, f.orb.x, f.orb.y, f.orb.z, 1, 0.02, 0.02, 0.02, 0.01);
        if (TossMath.caught(f.orb.distanceTo(aim.x, aim.y, aim.z), TossMath.CATCH)) {
            land(f);
            return true;
        }
        if (f.age >= TossMath.LIFE) {
            fizzle(f);
            return true;
        }
        return false;
    }

    private static void land(Flight f) {
        ServerPlayer target = f.target;
        StatsData data = stats(target);
        if (data == null) {
            fizzle(f);
            return;
        }
        Catch c = give(f, target, data);
        if (ZeroConfig.SERVER.teachKi.get()) {
            KnownKi.learn(target, f.thrower);
            KnownKi.learn(f.thrower, target);
        }
        f.level.sendParticles(f.dust, f.orb.x, f.orb.y, f.orb.z, 24, 0.35, 0.35, 0.35, 0.02);
        f.level.sendParticles(ParticleTypes.END_ROD, f.orb.x, f.orb.y, f.orb.z, 8, 0.2, 0.2, 0.2, 0.06);
        f.level.playSound(null, target.getX(), target.getY(), target.getZ(), MainSounds.ABSORB1.get(), SoundSource.PLAYERS, 0.6f, 1.4f);
        target.displayClientMessage(caughtLine(f, c).withStyle(ChatFormatting.AQUA), true);
        f.thrower.displayClientMessage(Component.translatableWithFallback("message.dmzzero.toss.landed", "%s caught it.",
                target.getGameProfile().getName()).withStyle(ChatFormatting.AQUA), true);
        caught++;
        lastCatch = c.kind();
        lastCharge = c.charge();
    }

    private record Catch(String kind, float charge, float gain) {
    }

    private static MutableComponent caughtLine(Flight f, Catch c) {
        String thrower = f.thrower.getGameProfile().getName();
        if (c.charge() > 0f) {
            return Component.translatableWithFallback("message.dmzzero.toss.caught_charge", "Caught %s's ki (charge +%s%%)",
                    thrower, Math.max(1, Math.round(c.charge())));
        }
        return Component.translatableWithFallback("message.dmzzero.toss.caught", "Caught %s's ki (+%s)", thrower, Math.round(c.gain()));
    }

    private static Catch give(Flight f, ServerPlayer target, StatsData data) {
        float max = data.getMaxEnergy();
        KiBlastEntity bomb = KiShareService.chargingGenki(target);
        if (bomb != null && bomb.absorbGenkiDonation(f.amount / Math.max(1f, max))) return new Catch("genki", 0f, f.amount);
        boolean revived = Transfusion.burst(target, data, f.thrower);
        TossCharge.Bought bought = revived ? TossCharge.NONE : TossCharge.buy(target, data, f.amount);
        ChargeCancel.bought(target, data, bought.spent());
        float before = data.getResources().getCurrentEnergy();
        float wanted = before + f.amount - bought.spent();
        if (wanted > max && ZeroConfig.SERVER.tossPastFull.get()) KiOvercharge.fillPast(target, data, wanted);
        else data.getResources().setCurrentEnergy(Math.min(max, wanted));
        float gain = Math.max(0f, data.getResources().getCurrentEnergy() - before);
        sync(target);
        String kind = revived ? "transfusion" : bought.added() > 0f ? "charge" : "energy";
        return new Catch(kind, bought.added(), gain);
    }

    private static void fizzle(Flight f) {
        f.level.sendParticles(ParticleTypes.POOF, f.orb.x, f.orb.y, f.orb.z, 6, 0.1, 0.1, 0.1, 0.02);
        f.level.playSound(null, f.orb.x, f.orb.y, f.orb.z, SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 0.3f, 1.8f);
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        FLIGHTS.clear();
        COOLDOWNS.clear();
    }

    private static StatsData stats(ServerPlayer player) {
        return StatsProvider.get(StatsCapability.INSTANCE, player).orElse(null);
    }

    private static void sync(ServerPlayer player) {
        if (player.connection != null) NetworkHandler.sendToTrackingEntityAndSelf(new StatsSyncS2C(player), player);
    }

    public static void resetCooldown(ServerPlayer player) {
        COOLDOWNS.start(player.getUUID(), 0, 0);
    }

    public static int inFlight() {
        return FLIGHTS.size();
    }

    public static int thrown() {
        return thrown;
    }

    public static int caught() {
        return caught;
    }

    public static int requests() {
        return requests;
    }

    public static String lastRequest() {
        return lastRequest;
    }

    public static String lastCatch() {
        return lastCatch;
    }

    public static float lastCharge() {
        return lastCharge;
    }
}
