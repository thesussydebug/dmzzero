package com.dmzzero.kishare;

import com.dmzzero.DMZZero;
import com.dmzzero.ZeroConfig;
import com.dmzzero.beam.BeamMath.V;
import com.dmzzero.duel.Countdown;
import com.dmzzero.duel.Duels;
import com.dmzzero.status.TickCost;
import com.dragonminez.common.init.MainEffects;
import com.dragonminez.common.init.item.consumables.SenzuBeanItem;
import com.dragonminez.common.stats.StatsCapability;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.stats.StatsProvider;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.items.ItemHandlerHelper;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID)
public final class SenzuToss {
    private static final int PICKUP_HELD_OFF_TICKS = 10;
    private static final int LATE_TICKS = 20;
    private static final double HAND_REACH = 0.6;
    private static final double HAND_DROP = 0.35;
    private static final double ITEM_GRAVITY = 0.04;
    private static final double DROPPED_SPEED_SHARE = 0.3;
    private static final long TICKS_PER_SECOND = 20L;
    private static final List<Flight> FLIGHTS = new ArrayList<>();
    private static final TossMath.Cooldowns COOLDOWNS = new TossMath.Cooldowns();
    private static final int COST = TickCost.id("ki.senzuToss", FLIGHTS::size);
    private static int caught;
    private static String lastCatch = "";

    private static final class Flight {
        final ServerLevel level;
        final ServerPlayer thrower;
        final ServerPlayer target;
        final ItemEntity bean;
        final V from;
        final int ticks;
        final double lift;
        int age;

        Flight(ServerLevel level, ServerPlayer thrower, ServerPlayer target, ItemEntity bean, V from, int ticks, double lift) {
            this.level = level;
            this.thrower = thrower;
            this.target = target;
            this.bean = bean;
            this.from = from;
            this.ticks = ticks;
            this.lift = lift;
        }
    }

    private SenzuToss() {
    }

    public static boolean isBean(ItemStack stack) {
        return !stack.isEmpty() && stack.getItem() instanceof SenzuBeanItem;
    }

    public static boolean wantsToss(ServerPlayer thrower) {
        return ZeroConfig.SERVER.senzuToss.get() && isBean(thrower.getMainHandItem());
    }

    public static String toss(ServerPlayer thrower, ServerPlayer target) {
        if (!ZeroConfig.SERVER.senzuToss.get()) return "disabled";
        ItemStack hand = thrower.getMainHandItem();
        if (!isBean(hand)) return "no_bean";
        if (target == thrower || !target.isAlive() || target.isSpectator()) return "no_target";
        StatsData data = stats(thrower);
        if (data == null || !KiToss.canThrow(thrower, data)) {
            tell(thrower, "cannot", "You can't throw right now.");
            return "cannot";
        }
        if (KiToss.tellIfKeptApart(thrower, target)) return "kept_apart";
        if (KiToss.tellIfTooFar(thrower, target)) return "too_far";
        long now = thrower.server.getTickCount();
        long wait = COOLDOWNS.remaining(thrower.getUUID(), now);
        if (wait > 0) {
            tell(thrower, "cooldown", "Senzu toss ready in %ss.", Countdown.secondsLeft(wait));
            return "cooldown";
        }
        COOLDOWNS.start(thrower.getUUID(), now, ZeroConfig.SERVER.senzuTossCooldown.get() * TICKS_PER_SECOND);
        lob(thrower, target, hand);
        return "ok";
    }

    private static void lob(ServerPlayer thrower, ServerPlayer target, ItemStack hand) {
        ItemStack one = hand.copyWithCount(1);
        if (!thrower.getAbilities().instabuild) hand.shrink(1);
        ServerLevel level = thrower.serverLevel();
        Vec3 look = thrower.getViewVector(1f);
        Vec3 from = thrower.getEyePosition().add(look.scale(HAND_REACH)).add(0, -HAND_DROP, 0);
        ItemEntity bean = new ItemEntity(level, from.x, from.y, from.z, one, 0, 0, 0);
        bean.setPickUpDelay(PICKUP_HELD_OFF_TICKS);
        level.addFreshEntity(bean);
        double distance = from.distanceTo(KiToss.catchPoint(target));
        FLIGHTS.add(new Flight(level, thrower, target, bean, v(from), BeanTossMath.flightTicks(distance), BeanTossMath.lift(distance)));
        thrower.swing(InteractionHand.MAIN_HAND, true);
        level.playSound(null, from.x, from.y, from.z, SoundEvents.SNOWBALL_THROW, SoundSource.PLAYERS, 0.5f, 0.7f);
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        boolean beforeBeansMove = event.phase == TickEvent.Phase.START;
        if (!beforeBeansMove || FLIGHTS.isEmpty()) return;
        long start = TickCost.start();
        step();
        TickCost.add(COST, start);
    }

    public static void step() {
        for (Iterator<Flight> it = FLIGHTS.iterator(); it.hasNext(); ) {
            if (caughtOrDropped(it.next())) it.remove();
        }
    }

    private static boolean caughtOrDropped(Flight f) {
        f.age++;
        boolean takenElsewhere = f.bean.isRemoved();
        if (takenElsewhere) return true;
        if (f.target.isRemoved() || !f.target.isAlive() || f.target.isSpectator() || f.target.level() != f.level
                || Duels.keptApart(f.thrower, f.target)) {
            drop(f);
            return true;
        }
        Vec3 aim = KiToss.catchPoint(f.target);
        if (f.bean.position().distanceTo(aim) <= BeanTossMath.CATCH) {
            land(f);
            return true;
        }
        if (f.age > f.ticks + LATE_TICKS) {
            drop(f);
            return true;
        }
        V next = BeanTossMath.at(f.from, v(aim), (double) f.age / f.ticks, f.lift);
        Vec3 move = new Vec3(next.x(), next.y(), next.z()).subtract(f.bean.position());
        if (!f.level.noCollision(f.bean, f.bean.getBoundingBox().move(move))) {
            drop(f);
            return true;
        }
        steer(f.bean, move);
        return false;
    }

    private static void steer(ItemEntity bean, Vec3 move) {
        bean.setDeltaMovement(move.x, move.y + ITEM_GRAVITY, move.z);
        bean.hasImpulse = true;
        bean.setPickUpDelay(PICKUP_HELD_OFF_TICKS);
    }

    private static void land(Flight f) {
        ServerPlayer target = f.target;
        ItemStack bean = f.bean.getItem().copy();
        f.bean.discard();
        String from = f.thrower.getGameProfile().getName();
        if (ZeroConfig.SERVER.senzuEatOnCatch.get() && needs(target, bean)) {
            tellThenEat(target, bean, from);
            lastCatch = "ate";
        } else {
            ItemHandlerHelper.giveItemToPlayer(target, bean);
            lastCatch = "kept";
            target.displayClientMessage(Component.translatableWithFallback("message.dmzzero.senzu_toss.caught",
                    "Caught a senzu bean from %s.", from).withStyle(ChatFormatting.GREEN), true);
        }
        if (!f.thrower.isRemoved()) f.thrower.displayClientMessage(Component.translatableWithFallback("message.dmzzero.toss.landed",
                "%s caught it.", target.getGameProfile().getName()).withStyle(ChatFormatting.GREEN), true);
        caught++;
    }

    private static void tellThenEat(ServerPlayer target, ItemStack bean, String from) {
        target.displayClientMessage(Component.translatableWithFallback("message.dmzzero.senzu_toss.ate",
                "%s tossed you a senzu bean.", from).withStyle(ChatFormatting.GREEN), true);
        eatSenzu(target, bean);
    }

    static boolean needs(ServerPlayer p, ItemStack bean) {
        if (!(bean.getItem() instanceof SenzuBeanItem item)) return false;
        if (!canEat(p, item)) return false;
        StatsData d = stats(p);
        SenzuBeanItem.SenzuType type = item.getSenzuType();
        float ki = d == null ? 0 : d.getResources().getCurrentEnergy(), kiMax = d == null ? 0 : d.getMaxEnergy();
        float st = d == null ? 0 : d.getResources().getCurrentStamina(), stMax = d == null ? 0 : d.getMaxStamina();
        return BeanTossMath.needs(type.restoresHealth(), type.restoresKi(), type.restoresStamina(), p.getHealth(), p.getMaxHealth(),
                ki, kiMax, st, stMax);
    }

    private static boolean canEat(ServerPlayer p, SenzuBeanItem item) {
        return !p.getCooldowns().isOnCooldown(item) && !p.hasEffect(MainEffects.STUN.get());
    }

    private static void eatSenzu(ServerPlayer p, ItemStack bean) {
        ItemStack copy = bean.copy();
        ForgeEventFactory.onItemUseFinish(p, copy, 0, bean.finishUsingItem(p.level(), p));
    }

    private static void drop(Flight f) {
        f.bean.setPickUpDelay(PICKUP_HELD_OFF_TICKS);
        f.bean.setDeltaMovement(f.bean.getDeltaMovement().scale(DROPPED_SPEED_SHARE));
        f.bean.hasImpulse = true;
    }

    private static V v(Vec3 p) {
        return new V(p.x, p.y, p.z);
    }

    private static StatsData stats(ServerPlayer player) {
        return StatsProvider.get(StatsCapability.INSTANCE, player).orElse(null);
    }

    private static void tell(ServerPlayer player, String why, String english, Object... args) {
        player.displayClientMessage(Component.translatableWithFallback("message.dmzzero.senzu_toss." + why, english, args)
                .withStyle(ChatFormatting.GRAY), true);
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        FLIGHTS.clear();
        COOLDOWNS.clear();
    }

    public static void resetCooldown(ServerPlayer player) {
        COOLDOWNS.start(player.getUUID(), 0, 0);
    }

    public static List<ItemEntity> inFlight() {
        List<ItemEntity> beans = new ArrayList<>();
        for (Flight f : FLIGHTS) beans.add(f.bean);
        return beans;
    }

    public static int caught() {
        return caught;
    }

    public static String lastCatch() {
        return lastCatch;
    }
}
