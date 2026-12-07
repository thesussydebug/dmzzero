package com.dmzzero.kishare;

import com.dmzzero.DMZZero;
import com.dmzzero.ZeroConfig;
import com.dmzzero.status.TickCost;
import com.dragonminez.common.init.entities.ki.KiBlastEntity;
import com.dragonminez.server.events.players.KiShareService;
import net.minecraft.ChatFormatting;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID)
public final class NatureGenki {
    private static final int COST = TickCost.id("ki.nature", () -> NatureGenki.CHARGES.size());
    private static final long TICKS_PER_MINUTE = 1200L;
    private static final int PLANT_SAMPLES = 160;
    private static final int STREAMS = 10;
    private static final int SAMPLE_FROM_ABOVE = 12;
    private static final int SAMPLE_DEPTH = 28;
    private static final double LIFE_STREAM_HEIGHT_SHARE = 0.6;
    private static final double PLANT_STREAM_LIFT = 0.6;
    private static final int FEWEST_THREAD_POINTS = 3;
    private static final int MOST_THREAD_POINTS = 14;
    private static final int BLOCKS_PER_THREAD_POINT = 2;
    private static final double THREAD_ARC_SHARE = 0.5;
    private static final Map<UUID, Charge> CHARGES = new HashMap<>();
    private static int gifts;
    private static int resting;

    private static final class Charge {
        final boolean allowed;
        double left;
        boolean started;

        Charge(boolean allowed, double budget) {
            this.allowed = allowed;
            this.left = budget;
        }
    }

    public record Gift(int animals, int villagers, int plants, double bars) {
    }

    private NatureGenki() {
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        long start = TickCost.start();
        serverTick(event);
        TickCost.add(COST, start);
    }

    private static void serverTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.getServer().getTickCount() % SharedConstants.TICKS_PER_SECOND != 0) return;
        if (!ZeroConfig.SERVER.nature.get()) {
            CHARGES.clear();
            return;
        }
        Set<UUID> live = new HashSet<>();
        for (ServerPlayer caster : event.getServer().getPlayerList().getPlayers()) {
            KiBlastEntity bomb = KiShareService.chargingGenki(caster);
            if (bomb == null) continue;
            live.add(bomb.getUUID());
            feed(caster, bomb, caster.serverLevel().getGameTime());
        }
        CHARGES.keySet().retainAll(live);
    }

    public static Gift feed(ServerPlayer caster, KiBlastEntity bomb, long now) {
        ServerLevel level = caster.serverLevel();
        BlockPos at = caster.blockPosition();
        NatureCooldowns store = NatureCooldowns.get(level);
        Charge c = CHARGES.get(bomb.getUUID());
        if (c == null) c = startCharge(caster, bomb, store, at, now);
        if (!c.allowed || c.left <= 0) return null;

        int range = ZeroConfig.SERVER.natureRange.get();
        List<LivingEntity> life = new ArrayList<>();
        int animals = 0, villagers = 0;
        for (LivingEntity e : livingAround(level, caster, range)) {
            if (e instanceof Animal) animals++;
            else if (e instanceof AbstractVillager) villagers++;
            else continue;
            life.add(e);
        }
        List<BlockPos> plants = new ArrayList<>();
        int hits = samplePlants(level, caster, range, plants);
        int plantCount = Math.round(NatureMath.MAX_PLANTS * hits / (float) PLANT_SAMPLES);
        double bars = NatureMath.give(c.left, NatureMath.perSecond(animals, villagers, plantCount));
        if (bars <= 0) return null;
        boolean donationCapped = !bomb.absorbGenkiDonation((float) bars);
        if (donationCapped) {
            c.left = 0;
            return null;
        }
        if (!c.started) firstGift(caster, level, store, at, now, c);
        c.left -= bars;
        threadsTowardTheBomb(level, life, plants, bomb.position().add(0, bomb.getBbHeight() / 2.0, 0));
        return new Gift(animals, villagers, plantCount, bars);
    }

    private static Charge startCharge(ServerPlayer caster, KiBlastEntity bomb, NatureCooldowns store, BlockPos at, long now) {
        long rest = store.remaining(at, now, ZeroConfig.SERVER.natureArea.get());
        Charge c = rest > 0 ? new Charge(false, 0) : new Charge(true, ZeroConfig.SERVER.natureBars.get());
        CHARGES.put(bomb.getUUID(), c);
        if (rest > 0) {
            resting++;
            caster.displayClientMessage(Component.translatableWithFallback("message.dmzzero.genki.resting",
                    "The land here is still recovering. (%s)", NatureMath.timeLeft(rest)).withStyle(ChatFormatting.GRAY), true);
        }
        return c;
    }

    private static List<LivingEntity> livingAround(ServerLevel level, ServerPlayer caster, int range) {
        AABB box = caster.getBoundingBox().inflate(range);
        return level.getEntitiesOfClass(LivingEntity.class, box, e -> e.isAlive() && e.distanceToSqr(caster) <= range * range);
    }

    private static void firstGift(ServerPlayer caster, ServerLevel level, NatureCooldowns store, BlockPos at, long now, Charge c) {
        c.started = true;
        gifts++;
        store.mark(at, now, ZeroConfig.SERVER.natureCooldown.get() * TICKS_PER_MINUTE);
        caster.displayClientMessage(Component.translatableWithFallback("message.dmzzero.genki.nature",
                "The world lends you its energy.").withStyle(ChatFormatting.AQUA), true);
        level.playSound(null, caster.getX(), caster.getY(), caster.getZ(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.0f, 0.8f);
    }

    private static int samplePlants(ServerLevel level, ServerPlayer caster, int range, List<BlockPos> found) {
        int hits = 0;
        int top = (int) caster.getY() + SAMPLE_FROM_ABOVE;
        for (int i = 0; i < PLANT_SAMPLES; i++) {
            double a = level.random.nextDouble() * Math.PI * 2;
            double r = Math.sqrt(level.random.nextDouble()) * range;
            int x = (int) Math.floor(caster.getX() + Math.cos(a) * r), z = (int) Math.floor(caster.getZ() + Math.sin(a) * r);
            BlockPos pos = topBlockIfAlive(level, x, top, z);
            if (pos == null) continue;
            hits++;
            if (found.size() < STREAMS) found.add(pos);
        }
        return hits;
    }

    private static BlockPos topBlockIfAlive(ServerLevel level, int x, int top, int z) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(x, top, z);
        for (int i = 0; i < SAMPLE_DEPTH; i++, pos.move(0, -1, 0)) {
            if (!level.isLoaded(pos)) return null;
            BlockState state = level.getBlockState(pos);
            if (state.isAir()) continue;
            return plant(state) ? pos.immutable() : null;
        }
        return null;
    }

    public static boolean plant(BlockState s) {
        return s.is(BlockTags.LEAVES) || s.is(BlockTags.FLOWERS) || s.is(BlockTags.CROPS) || s.is(BlockTags.SAPLINGS)
                || s.is(Blocks.GRASS_BLOCK) || s.is(Blocks.GRASS) || s.is(Blocks.TALL_GRASS) || s.is(Blocks.FERN)
                || s.is(Blocks.LARGE_FERN) || s.is(Blocks.MOSS_BLOCK) || s.is(Blocks.VINE) || s.is(Blocks.LILY_PAD);
    }

    private static void threadsTowardTheBomb(ServerLevel level, List<LivingEntity> life, List<BlockPos> plants, Vec3 bomb) {
        int n = 0;
        for (LivingEntity e : life) {
            if (n++ >= STREAMS) break;
            thread(level, e.position().add(0, e.getBbHeight() * LIFE_STREAM_HEIGHT_SHARE, 0), bomb);
        }
        for (BlockPos p : plants) {
            if (n++ >= STREAMS * 2) break;
            thread(level, Vec3.atCenterOf(p).add(0, PLANT_STREAM_LIFT, 0), bomb);
        }
    }

    private static void thread(ServerLevel level, Vec3 from, Vec3 to) {
        double length = from.distanceTo(to);
        int points = (int) Math.min(MOST_THREAD_POINTS, Math.max(FEWEST_THREAD_POINTS, length / BLOCKS_PER_THREAD_POINT));
        double arc = StreamMath.arc(length) * THREAD_ARC_SHARE;
        for (int i = 0; i < points; i++) {
            double t = (i + level.random.nextDouble()) / points;
            double[] p = StreamMath.point(from.x, from.y, from.z, to.x, to.y, to.z, t, arc);
            level.sendParticles(ParticleTypes.END_ROD, p[0], p[1], p[2], 1, 0.03, 0.03, 0.03, 0.005);
        }
        level.sendParticles(ParticleTypes.HAPPY_VILLAGER, from.x, from.y, from.z, 1, 0.2, 0.2, 0.2, 0);
    }

    public static void forgetCharge(UUID bomb) {
        CHARGES.remove(bomb);
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        CHARGES.clear();
    }

    public static int gifts() {
        return gifts;
    }

    public static int resting() {
        return resting;
    }
}
