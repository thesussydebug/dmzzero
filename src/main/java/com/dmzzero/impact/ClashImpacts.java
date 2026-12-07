package com.dmzzero.impact;

import com.dmzzero.DMZZero;
import com.dmzzero.ZeroConfig;
import com.dmzzero.kishare.StreamMath;
import com.dmzzero.network.ImpactPulseS2C;
import com.dmzzero.network.ZeroNetwork;
import com.dmzzero.status.TickCost;
import com.dragonminez.common.init.MainParticles;
import com.dragonminez.common.stats.StatsCapability;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.stats.StatsProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustColorTransitionOptions;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID)
public final class ClashImpacts {
    private static final int COST = TickCost.id("fighting.impacts", () -> ClashImpacts.ACTIVE.size() + ClashImpacts.FADING.size());
    private static final int MAX_CRACK_HEIGHT = 8;
    private static final int STALE_TICKS = 5;
    private static final double PULSE_RANGE = 40;
    private static final double END_PULSE_EXTRA_RANGE = 16;
    private static final int STANDOFF_BREAK_AGE = 80;
    private static final double STANDOFF_PULSE_RANGE = 24;
    private static final int CLASH_FULL_PUSH_AGE = 60;
    private static final int CLASH_BREAKER_ID_BASE = 1_930_000_000;
    private static final int CLASH_BREAKER_ID_SPAN = 200_000_000;
    private static final int WHITE = 0xFFFFFF;
    private static final Map<Object, Clash> ACTIVE = new IdentityHashMap<>();
    private static final List<Clash> FADING = new ArrayList<>();
    private static int nextId;
    private static int ended;
    private static int colored;
    private static int standoffsEnded;

    private ClashImpacts() {
    }

    static final class Clash {
        final ServerLevel level;
        final int tier;
        final ServerPlayer griefer;
        final boolean standoff;
        final List<ImpactServer.Crack> cracks = new ArrayList<>();
        List<LivingEntity> fighters = List.of();
        int[] colors = new int[0];
        Vec3 point;
        BlockPos ground;
        int age;
        long lastTick;
        long crackExpire = -1;

        Clash(ServerLevel level, int tier, ServerPlayer griefer, boolean standoff) {
            this.level = level;
            this.tier = tier;
            this.griefer = griefer;
            this.standoff = standoff;
        }
    }

    public static void tick(Object key, ServerLevel level, Vec3 point, Supplier<List<LivingEntity>> sides) {
        tick(key, level, point, sides, level.getServer().getTickCount());
    }

    static void tick(Object key, ServerLevel level, Vec3 point, Supplier<List<LivingEntity>> sides, long now) {
        tick(key, level, point, sides, now, false);
    }

    public static void standoff(Object key, ServerLevel level, Vec3 point, Supplier<List<LivingEntity>> sides) {
        tick(key, level, point, sides, level.getServer().getTickCount(), true);
    }

    public static void tick(Object key, ServerLevel level, Vec3 point, Supplier<List<LivingEntity>> sides, long now, boolean standoff) {
        tick(key, level, point, sides, null, now, standoff);
    }

    public static void tick(Object key, ServerLevel level, Vec3 point, Supplier<List<LivingEntity>> sides, Supplier<int[]> beamColors) {
        tick(key, level, point, sides, beamColors, level.getServer().getTickCount(), false);
    }

    static void tick(Object key, ServerLevel level, Vec3 point, Supplier<List<LivingEntity>> sides, Supplier<int[]> beamColors, long now, boolean standoff) {
        if (point == null || !(standoff ? ZeroConfig.SERVER.standoffs.get() : ZeroConfig.SERVER.clashes.get())) return;
        Clash c = clashIn(key, level, sides, beamColors, now, standoff);
        c.point = point;
        c.age++;
        c.lastTick = now;
        c.ground = ImpactWorld.groundAt(level, Mth.floor(point.x), Mth.floor(point.y), Mth.floor(point.z), MAX_CRACK_HEIGHT);
        float push = c.standoff ? StandoffMath.push(c.age) : Math.min(1f, c.age / (float) CLASH_FULL_PUSH_AGE);

        if (c.ground != null && ZeroConfig.SERVER.cracks.get()) grow(c, now, push);
        if (c.age % 4 == 0) sparksAndDust(c, level, point, push);
        if (c.age % 10 == 0) shakeNearby(c, level, point, push);
        reactWithTheWorld(c, level, point, push);
    }

    private static Clash clashIn(Object key, ServerLevel level, Supplier<List<LivingEntity>> sides, Supplier<int[]> beamColors, long now, boolean standoff) {
        Clash c = ACTIVE.get(key);
        if (c != null && c.level == level) return c;
        if (c != null) fadeCracksOut(c, now);
        List<LivingEntity> fighters = sides.get();
        Clash started = new Clash(level, tier(fighters), firstBreaker(fighters), standoff);
        started.fighters = fighters;
        started.colors = beamColors != null ? beamColors.get() : auraColors(fighters);
        ACTIVE.put(key, started);
        return started;
    }

    private static void sparksAndDust(Clash c, ServerLevel level, Vec3 point, float push) {
        if (c.standoff) {
            int n = 1 + Math.round((2 + c.tier) * push);
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, point.x, point.y, point.z, n, 0.25, 0.4, 0.25, 0.25);
            level.sendParticles(ParticleTypes.FIREWORK, point.x, point.y, point.z, Math.max(1, n / 2), 0.15, 0.25, 0.15, 0.03);
        } else {
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, point.x, point.y, point.z, 4 + c.tier, 0.3, 0.3, 0.3, 0.4);
        }
        colorSparks(c, c.standoff ? 1 + Math.round((1 + c.tier) * push) : 3 + c.tier);
        if (c.ground != null) {
            double r = ImpactMath.clashRadius(c.tier, c.age) * 0.4;
            int dust = c.standoff ? 1 + Math.round((2 + c.tier) * push) : 3 + c.tier;
            level.sendParticles(MainParticles.DUST.get(), point.x, c.ground.getY() + 1.1, point.z, dust, r, 0.1, r, 0.08);
        }
    }

    private static void shakeNearby(Clash c, ServerLevel level, Vec3 point, float push) {
        if (c.standoff) {
            ZeroNetwork.sendAround(level, point, STANDOFF_PULSE_RANGE, new ImpactPulseS2C(point.x, point.y, point.z,
                    (0.15f + 0.08f * c.tier) * push, (float) STANDOFF_PULSE_RANGE, 0, 0f, 0f));
        } else {
            ZeroNetwork.sendAround(level, point, PULSE_RANGE, new ImpactPulseS2C(point.x, point.y, point.z,
                    (0.3f + 0.15f * c.tier) * (0.5f + 0.5f * push), (float) PULSE_RANGE, 0, 0f, 0f));
        }
    }

    private static void reactWithTheWorld(Clash c, ServerLevel level, Vec3 point, float push) {
        boolean breaks = !c.standoff || c.age >= STANDOFF_BREAK_AGE;
        if (breaks && c.griefer != null && c.age % 8 == 0 && ImpactWorld.destructionAllowed(c.griefer)) {
            ImpactWorld.scatter(level, c.griefer, point, ImpactMath.clashRadius(c.tier, c.age), 10 + 4 * c.tier, c.standoff ? 1 : 2);
        }
        float bolt = c.standoff ? (c.age >= STANDOFF_BREAK_AGE ? 0.004f : 0f) : 0.01f;
        if (c.tier >= 4 && ZeroConfig.SERVER.lightning.get() && level.random.nextFloat() < bolt * c.tier) {
            ImpactWorld.strikeLightning(level, point, c.tier - 2);
        }
        if (ZeroConfig.SERVER.water.get() && c.age % 3 == 0) {
            ImpactWorld.spray(level, point, ImpactMath.clashRadius(c.tier, c.age), 2 + c.tier, push);
        }
        if (ZeroConfig.SERVER.lava.get() && c.age % 3 == 0) {
            LavaReactions.spit(level, point, ImpactMath.clashRadius(c.tier, c.age), 2 + c.tier, push);
        }
    }

    public static boolean isActive(Object key) {
        return ACTIVE.containsKey(key);
    }

    public static int standoffsEnded() {
        return standoffsEnded;
    }

    private static void endWithoutBlast(Clash c, long now) {
        standoffsEnded++;
        if (c.ground != null) {
            c.level.sendParticles(MainParticles.DUST.get(), c.point.x, c.ground.getY() + 1.1, c.point.z, 6 + 2 * c.tier, 0.8, 0.1, 0.8, 0.05);
        }
        fadeCracksOut(c, now);
    }

    private static void fadeCracksOut(Clash c, long now) {
        if (c.cracks.isEmpty()) return;
        c.crackExpire = now + ImpactServer.LINGER_TICKS;
        FADING.add(c);
    }

    public static void end(Object key, boolean someoneWon) {
        Clash c = ACTIVE.get(key);
        if (c != null) end(key, someoneWon, c.level.getServer().getTickCount());
    }

    public static void end(Object key, boolean someoneWon, long now) {
        Clash c = ACTIVE.remove(key);
        if (c == null || c.point == null) return;
        if (c.standoff) {
            endWithoutBlast(c, now);
            return;
        }
        ServerLevel level = c.level;
        Vec3 at = c.point;
        int tier = someoneWon ? c.tier : Math.max(1, c.tier - 1);
        ended++;
        ImpactWorld.shockwave(level, c.ground != null ? Vec3.atCenterOf(c.ground).add(0, 0.65, 0) : at,
                new ImpactProfile(tier, ImpactProfile.SHOCKWAVE));
        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, at.x, at.y, at.z, someoneWon ? 1 : 0, 0, 0, 0, 0);
        level.sendParticles(ParticleTypes.FLASH, at.x, at.y, at.z, 1, 0, 0, 0, 0);
        bothColorsRise(c, 10 + 4 * tier);
        ZeroNetwork.sendAround(level, at, PULSE_RANGE + END_PULSE_EXTRA_RANGE, new ImpactPulseS2C(at.x, at.y, at.z,
                1.0f + 0.4f * tier, (float) PULSE_RANGE + (float) END_PULSE_EXTRA_RANGE, WHITE, someoneWon ? 0.35f : 0.15f, someoneWon ? 0.08f : 0f));
        if (c.griefer != null && ImpactWorld.destructionAllowed(c.griefer)) blowUp(c, level, at, tier);
        if (ZeroConfig.SERVER.water.get()) ImpactWorld.splashRing(level, at, tier);
        if (ZeroConfig.SERVER.lava.get()) LavaReactions.erupt(level, at, tier);
        for (ImpactServer.Crack crack : c.cracks) crack.setStage(level, ImpactMath.FULL_CRACK_STAGE);
        fadeCracksOut(c, now);
    }

    private static void blowUp(Clash c, ServerLevel level, Vec3 at, int tier) {
        ImpactWorld.shatterAll(level, c.griefer, at, ImpactMath.shockwaveRadius(tier), 32 + 12 * tier);
        Ceilings.loosen(level, c.griefer, at, tier);
        if (tier < 3) return;
        for (ImpactServer.Crack crack : c.cracks) {
            if (level.random.nextFloat() < 0.5f) ImpactWorld.degrade(level, c.griefer, crack.pos);
        }
    }

    private static void grow(Clash c, long now, float push) {
        int max = ImpactMath.maxCracks(c.tier);
        int want = Math.min(max, Math.round(max * (0.2f + 0.8f * push)));
        if (c.cracks.size() < want && now % 3 == 0) {
            BlockPos pos = ImpactWorld.groundNear(c.level, Vec3.atCenterOf(c.ground).add(0, 0.5, 0), 0.0, ImpactMath.clashRadius(c.tier, c.age), 3);
            if (pos != null && !ImpactServer.Crack.anyAt(c.cracks, pos)) {
                ImpactServer.Crack crack = new ImpactServer.Crack(pos, c.cracks.size(), nextBreakerId(), now);
                c.cracks.add(crack);
                crack.show(c.level);
            }
        }
        int cap = ImpactMath.crackStageCap(push);
        for (ImpactServer.Crack crack : c.cracks) crack.growToward(c.level, cap, now);
    }

    private static int nextBreakerId() {
        nextId = (nextId + 1) % CLASH_BREAKER_ID_SPAN;
        return ImpactMath.fakeBreakerId(CLASH_BREAKER_ID_BASE + nextId);
    }

    static int tier(List<LivingEntity> fighters) {
        int[] tiers = new int[fighters.size()];
        for (int i = 0; i < fighters.size(); i++) {
            StatsData data = fighters.get(i) instanceof ServerPlayer p ? StatsProvider.get(StatsCapability.INSTANCE, p).orElse(null) : null;
            tiers[i] = data != null ? ImpactLookup.current(data).tier() : ImpactMath.NPC_CLASH_TIER;
        }
        return ImpactMath.clashTier(tiers);
    }

    static int[] auraColors(List<LivingEntity> fighters) {
        int[] out = new int[fighters.size()];
        for (int i = 0; i < out.length; i++) {
            StatsData data = StatsProvider.get(StatsCapability.INSTANCE, fighters.get(i)).orElse(null);
            out[i] = data == null ? WHITE : StreamMath.hex(data.getCharacter().getActiveAuraColor(), WHITE);
        }
        return out;
    }

    private static void colorSparks(Clash c, int perSide) {
        if (!ZeroConfig.SERVER.clashColors.get() || c.colors.length < 2 || c.fighters.size() < 2 || perSide <= 0) return;
        float size = ClashColors.dustSize(c.tier);
        double[] at = {c.point.x, c.point.y, c.point.z};
        for (int i = 0; i < 2; i++) {
            LivingEntity side = c.fighters.get(i);
            if (side == null) continue;
            double[] p = ClashColors.toward(at, new double[]{side.getX(), side.getY() + side.getBbHeight() * 0.6, side.getZ()}, 0.7);
            c.level.sendParticles(dust(c.colors[i], size), p[0], p[1], p[2], perSide, 0.25, 0.25, 0.25, 0.0);
        }
        c.level.sendParticles(new DustColorTransitionOptions(rgb(c.colors[0]), rgb(c.colors[1]), size), at[0], at[1], at[2],
                Math.max(1, perSide / 2), 0.15, 0.15, 0.15, 0.0);
        colored++;
    }

    private static void bothColorsRise(Clash c, int perSide) {
        if (!ZeroConfig.SERVER.clashColors.get() || c.colors.length < 2 || c.point == null) return;
        float size = ClashColors.dustSize(c.tier) + 0.5f;
        for (int i = 0; i < 2; i++) {
            c.level.sendParticles(dust(c.colors[i], size), c.point.x, c.point.y, c.point.z, perSide, 0.9, 0.9, 0.9, 0.0);
        }
        colored++;
    }

    private static DustParticleOptions dust(int color, float size) {
        return new DustParticleOptions(rgb(color), size);
    }

    private static Vector3f rgb(int color) {
        float[] c = StreamMath.rgb(color);
        return new Vector3f(c[0], c[1], c[2]);
    }

    public static int coloredCount() {
        return colored;
    }

    public static int[] colorsOf(Object key) {
        Clash c = ACTIVE.get(key);
        return c == null ? null : c.colors.clone();
    }

    static ServerPlayer firstBreaker(List<LivingEntity> fighters) {
        for (LivingEntity e : fighters) {
            if (e instanceof ServerPlayer p && ImpactWorld.destructionAllowed(p)) return p;
        }
        return null;
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        long start = TickCost.start();
        serverTick(event);
        TickCost.add(COST, start);
    }

    private static void serverTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        long now = event.getServer().getTickCount();
        if (!ACTIVE.isEmpty()) endStaleClashes(now);
        Iterator<Clash> it = FADING.iterator();
        while (it.hasNext()) {
            Clash c = it.next();
            if (now < c.crackExpire) continue;
            eraseCracks(c);
            it.remove();
        }
    }

    private static void endStaleClashes(long now) {
        List<Object> stale = new ArrayList<>();
        for (Map.Entry<Object, Clash> e : ACTIVE.entrySet()) if (now - e.getValue().lastTick > STALE_TICKS) stale.add(e.getKey());
        for (Object key : stale) end(key, false);
    }

    private static void eraseCracks(Clash c) {
        for (ImpactServer.Crack crack : c.cracks) crack.erase(c.level);
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        ACTIVE.clear();
        FADING.clear();
    }

    public static int cracksOf(Object key) {
        Clash c = ACTIVE.get(key);
        return c == null ? -1 : c.cracks.size();
    }

    public static int endedCount() {
        return ended;
    }

    public static int fadingCracks() {
        int n = 0;
        for (Clash c : FADING) n += c.cracks.size();
        return n;
    }

    public static void clearFading() {
        for (Clash c : FADING) eraseCracks(c);
        FADING.clear();
    }
}
