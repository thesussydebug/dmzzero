package com.dmzzero.flight;

import com.dmzzero.DMZZero;
import com.dmzzero.ZeroConfig;
import com.dmzzero.flight.FlightImpacts.Surface;
import com.dmzzero.status.TickCost;
import com.dragonminez.common.init.MainParticles;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID)
public final class RunningDust {
    private static final int COST = TickCost.id("travel.running", () -> RunningDust.TRACKS.size());
    private static final double IGNORED_HEIGHT = 0;
    private static final double FEET_PROBE_HEIGHT = 0.05;
    private static final double BEHIND_THE_FEET = 0.4;
    private static final Map<UUID, FlightMath.Track> TRACKS = new HashMap<>();
    private static int puffs;

    private RunningDust() {
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) return;
        if (!ZeroConfig.SERVER.runningDust.get()) return;
        long start = TickCost.start();
        step(player, player.position(), onFoot(player), Touchdowns.grounded(player));
        TickCost.add(COST, start);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        TRACKS.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onChangeDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        TRACKS.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        TRACKS.clear();
    }

    private static boolean onFoot(ServerPlayer player) {
        return player.isAlive() && !player.isSpectator() && !player.isPassenger() && !player.isInWater()
                && !player.isFallFlying() && !player.getAbilities().flying;
    }

    public static float step(ServerPlayer player, Vec3 at, boolean onFoot, boolean grounded) {
        if (!onFoot) {
            TRACKS.remove(player.getUUID());
            return 0f;
        }
        FlightMath.Track track = TRACKS.computeIfAbsent(player.getUUID(), id -> new FlightMath.Track(RunMath.SPAN));
        track.add(at.x, IGNORED_HEIGHT, at.z);
        float strength = RunMath.strength(track.speed(), ZeroConfig.SERVER.runningSpeed.get());
        if (strength <= 0f || !grounded) return 0f;
        return kick(player.serverLevel(), at, track.direction(), strength) ? strength : 0f;
    }

    private static boolean kick(ServerLevel level, Vec3 at, double[] dir, float strength) {
        BlockPos feet = BlockPos.containing(at.x, at.y + FEET_PROBE_HEIGHT, at.z);
        if (!level.isLoaded(feet)) return false;
        BlockState state = level.getBlockState(feet);
        Surface surface = state.isAir() ? null : FlightImpacts.surface(state, false);
        boolean grassOrSnow = surface == Surface.PLANTS || surface == Surface.SNOW;
        if (!grassOrSnow) {
            state = level.getBlockState(feet.below());
            boolean onEdge = state.isAir();
            if (onEdge) return false;
            surface = FlightImpacts.surface(state, false);
        }
        ParticleOptions bits = surface == Surface.GROUND ? MainParticles.DUST.get() : new BlockParticleOption(ParticleTypes.BLOCK, state);
        double x = at.x - dir[0] * BEHIND_THE_FEET, z = at.z - dir[2] * BEHIND_THE_FEET;
        level.sendParticles(bits, x, at.y + 0.1, z, RunMath.bits(strength), 0.2, 0.05, 0.2, 0.05 + 0.15 * strength);
        puffs++;
        return true;
    }

    public static void forget(UUID id) {
        TRACKS.remove(id);
    }

    public static int puffs() {
        return puffs;
    }
}
