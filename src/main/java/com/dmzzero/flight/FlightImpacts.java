package com.dmzzero.flight;

import com.dmzzero.DMZZero;
import com.dmzzero.ZeroConfig;
import com.dmzzero.beam.BeamWakeMath;
import com.dmzzero.impact.ImpactWorld;
import com.dmzzero.impact.Leaves;
import com.dmzzero.network.ImpactPulseS2C;
import com.dmzzero.network.ZeroNetwork;
import com.dmzzero.sound.FarSound;
import com.dmzzero.sound.SoundTravel;
import com.dmzzero.status.TickCost;
import com.dragonminez.common.init.MainParticles;
import com.dragonminez.common.stats.StatsCapability;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.stats.StatsProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityMountEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID)
public final class FlightImpacts {
    private static final int COST = TickCost.id("travel.flight", () -> FlightImpacts.STATES.size());
    private static final double BOOM_RANGE = 48;
    private static final double BOOM_SHATTER = 4.0;
    private static final int BOOM_SHATTER_CAP = 24;
    private static final double BOOM_LEAVES = 8.0;
    private static final int VAPOR_RING_POINTS = 48;
    private static final double BOW_AHEAD = 1.2;
    private static final double SERVER_LAG_TICKS = 2.0;
    private static final double BOW_SPREAD = 0.6;
    private static final double WATER_SURFACE_HEIGHT = 0.9;
    private static final double THINNEST_TOP = 0.1;
    private static final String FLY_SKILL = "fly";
    private static final Map<UUID, State> STATES = new HashMap<>();
    private static int wakes;
    private static int booms;

    public enum Surface { WATER, PLANTS, LEAVES, SAND, SNOW, GROUND }

    static final class State {
        final FlightMath.Track track = new FlightMath.Track();
        final FlightMath.Boom boom = new FlightMath.Boom();
    }

    private FlightImpacts() {
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        long start = TickCost.start();
        playerTick(event);
        TickCost.add(COST, start);
    }

    private static void playerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) return;
        boolean touchdowns = Touchdowns.enabled();
        boolean flight = ZeroConfig.SERVER.wake.get() || ZeroConfig.SERVER.sonicBoom.get() || ZeroConfig.SERVER.throughTrees.get();
        Entity nimbus = steeredNimbus(player);
        if (!touchdowns && !flight && nimbus == null) return;
        boolean keepsFlySkill = flySkill(player);
        long now = player.server.getTickCount();
        if (touchdowns) Touchdowns.step(player, player.position(), Touchdowns.grounded(player), keepsFlySkill, now);
        if (nimbus != null) glide(player, nimbus.position());
        else if (flight) step(player, player.position(), keepsFlySkill && airborne(player), now);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        STATES.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onChangeDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        State s = STATES.get(event.getEntity().getUUID());
        if (s != null) s.track.reset();
    }

    @SubscribeEvent
    public static void onMount(EntityMountEvent event) {
        if (event.getLevel().isClientSide() || !(event.getEntityMounting() instanceof ServerPlayer player)) return;
        State s = STATES.get(player.getUUID());
        if (s != null) s.track.reset();
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        STATES.clear();
    }

    private static boolean airborne(ServerPlayer player) {
        return player.isAlive() && !player.isSpectator() && !player.onGround() && !player.isInWater() && !player.isPassenger();
    }

    public static boolean flySkill(Player player) {
        StatsData data = StatsProvider.get(StatsCapability.INSTANCE, player).orElse(null);
        return data != null && data.getSkills().isSkillActive(FLY_SKILL);
    }

    public static void step(ServerPlayer player, Vec3 at, boolean flying, long now) {
        State s = STATES.computeIfAbsent(player.getUUID(), id -> new State());
        if (!flying) {
            s.track.reset();
            s.boom.update(0, 1, now);
            return;
        }
        s.track.add(at.x, at.y, at.z);
        double speed = s.track.speed();
        if (speed > peakSpeed) peakSpeed = speed;
        ServerLevel level = player.serverLevel();
        if (ZeroConfig.SERVER.sonicBoom.get() && s.boom.update(speed, ZeroConfig.SERVER.boomSpeed.get(), now)) {
            boom(level, player, at, s.track.direction(), speed);
        }
        if (ZeroConfig.SERVER.wake.get() && speed >= ZeroConfig.SERVER.wakeSpeed.get()) wake(level, at, s.track.direction(), speed);
        if (ZeroConfig.SERVER.throughTrees.get() && speed >= ZeroConfig.SERVER.throughSpeed.get()) {
            ThroughTrees.clear(level, player, at, s.track.direction(), speed);
        }
    }

    @Nullable
    private static Entity steeredNimbus(ServerPlayer player) {
        Entity ridden = player.getVehicle();
        boolean steers = Nimbus.is(ridden) && ridden.getControllingPassenger() == player;
        return steers && ZeroConfig.SERVER.nimbusWake.get() ? ridden : null;
    }

    public static void glide(ServerPlayer player, Vec3 at) {
        State s = STATES.computeIfAbsent(player.getUUID(), id -> new State());
        s.track.add(at.x, at.y, at.z);
        double speed = s.track.speed();
        if (speed >= ZeroConfig.SERVER.wakeSpeed.get()) wake(player.serverLevel(), at, s.track.direction(), speed);
    }

    static void wake(ServerLevel level, Vec3 at, double[] dir, double speed) {
        int maxHeight = ZeroConfig.SERVER.wakeHeight.get();
        int x = Mth.floor(at.x), z = Mth.floor(at.z);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(x, Mth.floor(at.y), z);
        for (int i = 0; i <= maxHeight + 1; i++, pos.move(0, -1, 0)) {
            if (!level.isLoaded(pos)) return;
            BlockState state = level.getBlockState(pos);
            boolean water = level.getFluidState(pos).is(FluidTags.WATER);
            if (state.isAir() && !water) continue;
            double top = water ? pos.getY() + WATER_SURFACE_HEIGHT : pos.getY() + Math.max(THINNEST_TOP, state.getShape(level, pos).max(Direction.Axis.Y));
            float strength = FlightMath.wake(speed, at.y - top, ZeroConfig.SERVER.wakeSpeed.get(), maxHeight);
            if (strength <= 0f) return;
            spray(level, surface(state, water), state, at.x, top, at.z, dir, strength, speed);
            wakes++;
            return;
        }
    }

    public static Surface surface(BlockState state, boolean water) {
        if (water) return Surface.WATER;
        if (state.is(BlockTags.LEAVES)) return Surface.LEAVES;
        if (state.is(BlockTags.REPLACEABLE) || state.is(BlockTags.FLOWERS) || state.is(BlockTags.CROPS) || state.is(BlockTags.SAPLINGS)) {
            return state.is(Blocks.SNOW) ? Surface.SNOW : Surface.PLANTS;
        }
        if (state.is(BlockTags.SNOW) || state.is(Blocks.POWDER_SNOW)) return Surface.SNOW;
        if (state.is(BlockTags.SAND) || state.is(Blocks.GRAVEL) || state.is(BlockTags.DIRT) && !state.is(Blocks.GRASS_BLOCK)) return Surface.SAND;
        return Surface.GROUND;
    }

    private static void spray(ServerLevel level, Surface surface, BlockState state, double x, double y, double z, double[] dir, float strength, double speed) {
        double[] side = BeamWakeMath.side(dir[0], dir[2]);
        double sideX = side[0], sideZ = side[1];
        int n = 2 + Math.round(8 * strength);
        double out = 0.15 + 0.35 * strength;
        double aheadDistance = BOW_AHEAD + speed * SERVER_LAG_TICKS;
        double aheadX = x + dir[0] * aheadDistance, aheadZ = z + dir[2] * aheadDistance;
        bowWave(level, bits(surface, state), aheadX, y, aheadZ, sideX, sideZ, out, strength, n);
        if (surface == Surface.WATER) {
            waterWake(level, x, y, z, dir, sideX, sideZ, aheadX, aheadZ, out, strength, n);
        } else if (surface == Surface.LEAVES || surface == Surface.PLANTS) {
            if (level.random.nextFloat() < 0.1f * strength) {
                level.playSound(null, x, y, z, SoundEvents.AZALEA_LEAVES_BREAK, SoundSource.PLAYERS, 0.3f * strength, 1.3f);
            }
        } else {
            level.sendParticles(MainParticles.DUST.get(), x - dir[0], y + 0.2, z - dir[2], n, 0.4, 0.05, 0.4, 0.04);
        }
    }

    private static ParticleOptions bits(Surface surface, BlockState state) {
        return switch (surface) {
            case WATER -> ParticleTypes.SPLASH;
            case SNOW -> ParticleTypes.SNOWFLAKE;
            case PLANTS, LEAVES, SAND -> new BlockParticleOption(ParticleTypes.BLOCK, state);
            case GROUND -> MainParticles.DUST.get();
        };
    }

    private static void bowWave(ServerLevel level, ParticleOptions bits, double aheadX, double y, double aheadZ, double sideX, double sideZ,
                                           double out, float strength, int n) {
        for (int side = -1; side <= 1; side += 2) {
            double px = aheadX + sideX * side * BOW_SPREAD, pz = aheadZ + sideZ * side * BOW_SPREAD;
            for (int i = 0; i < n; i++) {
                level.sendParticles(bits, px, y + 0.1, pz, 0, sideX * side * out, 0.35 + 0.35 * strength, sideZ * side * out, 1.0);
            }
        }
    }

    private static void waterWake(ServerLevel level, double x, double y, double z, double[] dir, double sideX, double sideZ, double aheadX, double aheadZ,
                                  double out, float strength, int n) {
        for (int side = -1; side <= 1; side += 2) {
            level.sendParticles(ParticleTypes.FISHING, x + sideX * side * 0.4, y + 0.1, z + sideZ * side * 0.4, 0,
                    sideX * side * 0.2 - dir[0] * 0.1, 0, sideZ * side * 0.2 - dir[2] * 0.1, 1.0);
        }
        level.sendParticles(ParticleTypes.SPLASH, x - dir[0], y + 0.1, z - dir[2], n * 2, 0.5, 0.05, 0.5, 0.3 + 0.3 * strength);
        whiteMist(level, y, dir, sideX, sideZ, aheadX, aheadZ, out, strength, n);
        level.sendParticles(ParticleTypes.BUBBLE_POP, x, y + 0.1, z, 2 + n, 0.4, 0.02, 0.4, 0.02);
        if (strength > 0.5f) level.sendParticles(ParticleTypes.FALLING_WATER, x - dir[0], y + 0.8, z - dir[2], 2, 0.3, 0.2, 0.3, 0.0);
        if (level.random.nextFloat() < 0.15f * strength) {
            level.playSound(null, x, y, z, SoundEvents.PLAYER_SPLASH, SoundSource.PLAYERS, 0.25f * strength, 1.2f);
        }
    }

    private static void whiteMist(ServerLevel level, double y, double[] dir, double sideX, double sideZ, double aheadX, double aheadZ,
                                                            double out, float strength, int n) {
        for (int side = -1; side <= 1; side += 2) {
            for (int i = 0; i < 2 + n / 2; i++) {
                double back = level.random.nextDouble() * 1.5;
                level.sendParticles(ParticleTypes.CLOUD, aheadX - dir[0] * back + sideX * side * 0.5, y + 0.2, aheadZ - dir[2] * back + sideZ * side * 0.5, 0,
                        sideX * side * out * 0.8, 0.12 + 0.2 * strength, sideZ * side * out * 0.8, 1.0);
            }
        }
    }

    static void boom(ServerLevel level, ServerPlayer player, Vec3 at, double[] dir, double speed) {
        booms++;
        double x = at.x, y = at.y + player.getBbHeight() * 0.5, z = at.z;
        vaporCone(level, x, y, z, dir);
        level.sendParticles(ParticleTypes.EXPLOSION, x - dir[0], y - dir[1], z - dir[2], 1, 0, 0, 0, 0);
        level.sendParticles(ParticleTypes.FLASH, x, y, z, 1, 0, 0, 0, 0);
        level.playSound(null, x, y, z, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 2.0f, 0.55f);
        farBlast(level, x, y, z);
        ZeroNetwork.sendAround(level, at, BOOM_RANGE, new ImpactPulseS2C(x, y, z, 1.1f, (float) BOOM_RANGE, 0xFFFFFF, 0.12f, 0f));
        if (ImpactWorld.destructionAllowed(player)) ImpactWorld.shatterAll(level, player, new Vec3(x, y, z), BOOM_SHATTER, BOOM_SHATTER_CAP);
        Leaves.tear(level, new Vec3(x, y, z), BOOM_LEAVES, 1f);
        DMZZero.LOG.debug("sonic boom by {} at {} b/t", player.getGameProfile().getName(), String.format("%.2f", speed));
    }

    private static void vaporCone(ServerLevel level, double x, double y, double z, double[] dir) {
        double ax = dir[0], ay = dir[1], az = dir[2];
        double[][] ring = FlightMath.ringAround(dir);
        double[] u = ring[0], v = ring[1];
        for (int i = 0; i < VAPOR_RING_POINTS; i++) {
            double a = Math.PI * 2 * i / VAPOR_RING_POINTS;
            double cos = Math.cos(a), sin = Math.sin(a);
            double rx = u[0] * cos + v[0] * sin, ry = u[1] * cos + v[1] * sin, rz = u[2] * cos + v[2] * sin;
            level.sendParticles(ParticleTypes.CLOUD, x + rx * 1.2, y + ry * 1.2, z + rz * 1.2, 0,
                    rx * 0.35 - ax * 0.15, ry * 0.35 - ay * 0.15, rz * 0.35 - az * 0.15, 1.0);
            level.sendParticles(ParticleTypes.POOF, x + rx * 0.6 - ax, y + ry * 0.6 - ay, z + rz * 0.6 - az, 0,
                    rx * 0.12, ry * 0.12, rz * 0.12, 1.0);
        }
    }

    private static void farBlast(ServerLevel level, double x, double y, double z) {
        if (FarSound.on()) {
            FarSound.play(level, new Vec3(x, y, z), SoundEvents.FIREWORK_ROCKET_LARGE_BLAST_FAR, SoundSource.PLAYERS, 0.6f, ZeroConfig.SERVER.soundRange.get());
        } else {
            level.playSound(null, x, y, z, SoundEvents.FIREWORK_ROCKET_LARGE_BLAST_FAR, SoundSource.PLAYERS, SoundTravel.SOURCE_VOLUME, 0.6f);
        }
    }

    private static volatile double peakSpeed;

    public static double takePeakSpeed() {
        double p = peakSpeed;
        peakSpeed = 0;
        return p;
    }

    public static int wakes() {
        return wakes;
    }

    public static int booms() {
        return booms;
    }
}
