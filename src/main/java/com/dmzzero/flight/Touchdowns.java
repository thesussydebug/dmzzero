package com.dmzzero.flight;

import com.dmzzero.DMZZero;
import com.dmzzero.ZeroConfig;
import com.dmzzero.flight.TouchdownMath.Event;
import com.dmzzero.flight.TouchdownMath.Feet;
import com.dmzzero.heal.WorldHealing;
import com.dmzzero.impact.ImpactWorld;
import com.dragonminez.common.init.MainGameRules;
import com.dragonminez.common.init.MainParticles;
import com.dragonminez.common.init.MainSounds;
import com.dragonminez.server.util.GravityLogic;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.common.Tags;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID)
public final class Touchdowns {
    private static final int MAX_FLATTENED = 12;
    private static final double GROUND_GAP = 0.06;
    private static final double GROUND_PROBE_DEPTH = 0.2;
    private static final double FLATTENED_SHARE_OF_RING = 0.8;
    private static final float HARD_LANDING = 0.75f;
    private static final double HEAVY_LOAD = 0.5;
    private static final Map<UUID, Feet> FEET = new HashMap<>();
    private static int takeoffs;
    private static int landings;
    private static int flattened;
    private static Vec3 lastAt = Vec3.ZERO;
    private static boolean testQuiet;

    private Touchdowns() {
    }

    public static boolean enabled() {
        return ZeroConfig.SERVER.takeoffs.get() || ZeroConfig.SERVER.landings.get();
    }

    public static boolean grounded(ServerPlayer player) {
        return player.onGround() || standsOnBlock(player);
    }

    private static boolean standsOnBlock(ServerPlayer player) {
        return !player.level().noCollision(player, player.getBoundingBox().move(0, -GROUND_GAP, 0));
    }

    public static Event step(ServerPlayer player, Vec3 at, boolean onGround, boolean flySkill, long now) {
        if (!player.isAlive() || !TouchdownMath.tracks(player.isSpectator(), player.isPassenger(), player.isInWater(), player.getAbilities().flying, flySkill)) {
            FEET.remove(player.getUUID());
            return Event.NONE;
        }
        Feet feet = FEET.computeIfAbsent(player.getUUID(), id -> new Feet());
        double load = feet.dropped(at.y, onGround) ? load(player) : 0;
        double takeoffSpeed = ZeroConfig.SERVER.takeoffSpeed.get();
        double landingSpeed = TouchdownMath.landingSpeed(ZeroConfig.SERVER.landingSpeed.get(), ZeroConfig.SERVER.heavyLandingSpeed.get(), load);
        double extraFall = feet.touchesDown(onGround) ? GravityLogic.getFallExtra(player) : 0;
        Event event = feet.step(at.x, at.y, at.z, onGround, flySkill, now, takeoffSpeed, landingSpeed, extraFall);
        if (event == Event.TAKEOFF && ZeroConfig.SERVER.takeoffs.get()) {
            takeoff(player, new Vec3(feet.groundX(), feet.groundY(), feet.groundZ()), TouchdownMath.strength(feet.speed(), takeoffSpeed));
        } else if (event == Event.LANDING && ZeroConfig.SERVER.landings.get()) {
            land(player, at, TouchdownMath.strength(feet.speed(), landingSpeed), load);
        }
        return event;
    }

    private static double load(ServerPlayer player) {
        if (!ZeroConfig.SERVER.heavyLandings.get()) return 0;
        return TouchdownMath.load(GravityLogic.getEffectiveWeight(player), GravityLogic.getIdealWeight(player));
    }

    static void takeoff(ServerPlayer player, Vec3 ground, float strength) {
        ServerLevel level = player.serverLevel();
        takeoffs++;
        lastAt = ground;
        dustRing(level, ground, strength, 0, groundUnder(level, ground));
        if (!quiet(ZeroConfig.SERVER.takeoffSound)) {
            level.playSound(null, ground.x, ground.y, ground.z, MainSounds.ZANZOKEN.get(), SoundSource.PLAYERS, 0.4f + 0.4f * strength, 0.8f);
        }
        if (ImpactWorld.destructionAllowed(player)) {
            double radius = TouchdownMath.ringRadius(strength) * FLATTENED_SHARE_OF_RING;
            int n = flatten(level, player, ground, radius);
            flattened += n;
            DMZZero.LOG.debug("takeoff by {} at {}: strength {}, blew away {} within {}", player.getGameProfile().getName(), ground,
                    String.format("%.2f", strength), n, String.format("%.2f", radius));
        }
    }

    static void land(ServerPlayer player, Vec3 at, float strength, double load) {
        ServerLevel level = player.serverLevel();
        landings++;
        lastAt = at;
        BlockState under = groundUnder(level, at);
        dustRing(level, at, strength, load, under);
        if (!quiet(ZeroConfig.SERVER.landingSound)) landingSounds(level, player, at, strength, load, under);
    }

    private static boolean quiet(ForgeConfigSpec.BooleanValue sound) {
        return testQuiet || !sound.get();
    }

    private static void landingSounds(ServerLevel level, ServerPlayer player, Vec3 at, float strength, double load, BlockState under) {
        level.playSound(null, at.x, at.y, at.z, SoundEvents.PLAYER_BIG_FALL, SoundSource.PLAYERS, 0.7f + 0.5f * strength, TouchdownMath.deeper(0.7f, load));
        if (!under.isAir()) {
            level.playSound(null, at.x, at.y, at.z, under.getSoundType(level, groundProbe(at), player).getFallSound(),
                    SoundSource.PLAYERS, 0.8f + 0.4f * strength, 0.6f);
        }
        if (strength >= HARD_LANDING || load >= HEAVY_LOAD) {
            float volume = 0.35f * (float) Math.max(strength, load);
            level.playSound(null, at.x, at.y, at.z, MainSounds.KI_EXPLOSION_IMPACT.get(), SoundSource.PLAYERS, volume, TouchdownMath.deeper(0.7f, load));
        }
    }

    private static void dustRing(ServerLevel level, Vec3 at, float strength, double load, BlockState under) {
        double reach = TouchdownMath.heavier(TouchdownMath.ringRadius(strength), load);
        int n = (int) Math.round(TouchdownMath.heavier(14 + 18 * strength, load));
        double out = reach / 9.0;
        for (int i = 0; i < n; i++) {
            double a = Math.PI * 2 * i / n + level.random.nextDouble() * 0.2;
            double cos = Math.cos(a), sin = Math.sin(a);
            level.sendParticles(MainParticles.DUST.get(), at.x + cos * 0.5, at.y + 0.1, at.z + sin * 0.5, 0, cos * out, 0.015, sin * out, 1.0);
            if (i % 3 == 0) level.sendParticles(ParticleTypes.POOF, at.x + cos * 0.7, at.y + 0.15, at.z + sin * 0.7, 0, cos * out * 0.6, 0.02, sin * out * 0.6, 1.0);
        }
        if (!under.isAir() && under.getRenderShape() != RenderShape.INVISIBLE) {
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, under), at.x, at.y + 0.1, at.z, 6 + Math.round(14 * strength), reach * 0.3, 0.05, reach * 0.3, 0.15);
        }
    }

    private static BlockPos groundProbe(Vec3 at) {
        return BlockPos.containing(at.x, at.y - GROUND_PROBE_DEPTH, at.z);
    }

    private static BlockState groundUnder(ServerLevel level, Vec3 at) {
        BlockPos pos = groundProbe(at);
        return level.isLoaded(pos) ? level.getBlockState(pos) : Blocks.AIR.defaultBlockState();
    }

    static int flatten(ServerLevel level, ServerPlayer player, Vec3 ground, double radius) {
        int n = 0;
        for (BlockPos p : blownAwayClosestFirst(level, BlockPos.containing(ground), radius)) {
            if (n >= MAX_FLATTENED) break;
            BlockState state = level.getBlockState(p);
            if (!MainGameRules.canKiGrief(level, p, player)) continue;
            if (WorldHealing.breakBlock(level, p, state, false, player)) n++;
        }
        return n;
    }

    private static List<BlockPos> blownAwayClosestFirst(ServerLevel level, BlockPos center, double radius) {
        int r = Mth.ceil(radius);
        double r2 = radius * radius;
        List<BlockPos> found = new ArrayList<>();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                if (dx * dx + dz * dz > r2) continue;
                pos.set(center.getX() + dx, center.getY(), center.getZ() + dz);
                if (level.isLoaded(pos) && blowsAway(level.getBlockState(pos))) found.add(pos.immutable());
            }
        }
        found.sort(Comparator.comparingDouble(p -> p.distSqr(center)));
        return found;
    }

    static boolean blowsAway(BlockState state) {
        if (!ImpactWorld.fragile(state) || state.is(Tags.Blocks.GLASS) || state.is(Tags.Blocks.GLASS_PANES)) return false;
        boolean tallPlant = state.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF);
        return !tallPlant && !state.is(BlockTags.LEAVES);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        FEET.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onChangeDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        FEET.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        FEET.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        FEET.clear();
    }

    public static void forget(UUID id) {
        FEET.remove(id);
    }

    public static int takeoffs() {
        return takeoffs;
    }

    public static int landings() {
        return landings;
    }

    public static int flattened() {
        return flattened;
    }

    public static Vec3 lastAt() {
        return lastAt;
    }

    public static void setTestQuiet(boolean quiet) {
        testQuiet = quiet;
    }
}
