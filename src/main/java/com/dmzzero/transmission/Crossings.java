package com.dmzzero.transmission;

import com.dmzzero.DMZZero;
import com.dmzzero.ZeroConfig;
import com.dmzzero.lift.Arenas;
import com.dmzzero.lift.Carries;
import com.dmzzero.lift.CarryMath;
import com.dmzzero.status.TickCost;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.portal.PortalInfo;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.common.util.ITeleporter;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityTravelToDimensionEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Function;

@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID)
public final class Crossings {
    private static final long NOT_YET = -1;
    private static final Map<UUID, Trip> TRIPS = new HashMap<>();
    private static final int COST = TickCost.id("travel.lifts", () -> Crossings.TRIPS.size());
    private static int brought;

    private Crossings() {
    }

    private record Trip(ResourceKey<Level> from, UUID mob, Component name, List<UUID> riders, long arrived) {
        Trip landed(long tick) {
            return new Trip(from, mob, name, riders, tick);
        }

        Trip seated() {
            return new Trip(from, mob, name, List.of(), arrived);
        }
    }

    private record Spot(Vec3 at, float yaw) implements ITeleporter {
        @Override
        public PortalInfo getPortalInfo(Entity entity, ServerLevel to, Function<ServerLevel, PortalInfo> vanilla) {
            return new PortalInfo(at, Vec3.ZERO, yaw, entity.getXRot());
        }

        @Override
        public Entity placeEntity(Entity entity, ServerLevel from, ServerLevel to, float yaw, Function<Boolean, Entity> place) {
            return place.apply(false);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onTravel(EntityTravelToDimensionEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer carrier)) return;
        TRIPS.remove(carrier.getUUID());
        if (!ZeroConfig.SERVER.liftThroughPortals.get() || !carrier.isVehicle()) return;
        Entity mob = carrier.getPassengers().stream().filter(Carries::heldByPlayer).findFirst().orElse(null);
        List<UUID> riders = Shoulders.moving(carrier) ? List.of()
                : carrier.getPassengers().stream().filter(e -> e instanceof ServerPlayer).map(Entity::getUUID).toList();
        if (mob == null && riders.isEmpty()) return;
        TRIPS.put(carrier.getUUID(), new Trip(carrier.level().dimension(), mob == null ? null : mob.getUUID(),
                mob == null ? null : mob.getDisplayName(), riders, NOT_YET));
    }

    @SubscribeEvent
    public static void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer carrier) landed(carrier, event.getFrom());
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer carrier)) return;
        if (event.isEndConquered()) landed(carrier, Level.END);
        else TRIPS.remove(carrier.getUUID());
    }

    private static void landed(ServerPlayer carrier, ResourceKey<Level> from) {
        Trip trip = TRIPS.get(carrier.getUUID());
        if (trip == null) return;
        if (trip.from().equals(from)) TRIPS.put(carrier.getUUID(), trip.landed(carrier.server.getTickCount()));
        else TRIPS.remove(carrier.getUUID());
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        long start = TickCost.start();
        MinecraftServer server = event.getServer();
        if (!TRIPS.isEmpty()) settleAll(server);
        if (ZeroConfig.SERVER.liftThroughPortals.get()) {
            for (ServerPlayer carrier : server.getPlayerList().getPlayers().stream().filter(Crossings::carries).toList()) usePortal(carrier);
        }
        TickCost.add(COST, start);
    }

    private static void settleAll(MinecraftServer server) {
        long now = server.getTickCount();
        List<UUID> due = TRIPS.entrySet().stream().filter(e -> e.getValue().arrived() != NOT_YET).map(Map.Entry::getKey).toList();
        for (UUID id : due) settle(server, id, now);
    }

    private static void settle(MinecraftServer server, UUID id, long now) {
        Trip trip = TRIPS.get(id);
        ServerPlayer carrier = server.getPlayerList().getPlayer(id);
        if (trip == null || trip.arrived() == NOT_YET) return;
        if (carrier == null) {
            TRIPS.remove(id);
            return;
        }
        if (!trip.riders().isEmpty()) {
            List<ServerPlayer> riders = trip.riders().stream().map(server.getPlayerList()::getPlayer).filter(Objects::nonNull).toList();
            Shoulders.reseat(riders, carrier, carrier.serverLevel(), false);
            trip = trip.seated();
        }
        if (trip.mob() == null || bring(server, carrier, trip, now)) TRIPS.remove(id);
        else TRIPS.put(id, trip);
    }

    private static boolean bring(MinecraftServer server, ServerPlayer carrier, Trip trip, long now) {
        ServerLevel to = carrier.serverLevel();
        ServerLevel from = server.getLevel(trip.from());
        Entity mob = from == null ? null : from.getEntity(trip.mob());
        if (mob == null) mob = to.getEntity(trip.mob());
        if (mob == null || !mob.isAlive() || mob.isPassenger() || mob.isVehicle() || Arenas.holds(carrier)) return stayed(carrier, trip);
        if (!to.isPositionEntityTicking(carrier.blockPosition())) return !CarryMath.crossing(trip.arrived(), now) && stayed(carrier, trip);
        Entity moved = mob.level() == to ? mob : mob.changeDimension(to, new Spot(carrier.position(), carrier.getYRot()));
        if (moved == null) return stayed(carrier, trip);
        if (moved == mob) mob.teleportTo(carrier.getX(), carrier.getY(), carrier.getZ());
        if ("ok".equals(Carries.lift(carrier, moved))) brought++;
        return true;
    }

    private static boolean stayed(ServerPlayer carrier, Trip trip) {
        carrier.displayClientMessage(Component.translatableWithFallback("message.dmzzero.carry.stayed", "%s stayed behind.", trip.name())
                .withStyle(ChatFormatting.GRAY), true);
        return true;
    }

    private static boolean carries(ServerPlayer p) {
        return p.isVehicle() && !p.isPassenger() && !p.isSpectator() && !p.isSleeping()
                && p.getPassengers().stream().allMatch(e -> e instanceof ServerPlayer || Carries.heldByPlayer(e));
    }

    private static void usePortal(ServerPlayer carrier) {
        ServerLevel level = carrier.serverLevel();
        AABB box = carrier.getBoundingBox();
        BlockPos min = BlockPos.containing(box.minX + 1.0E-7, box.minY + 1.0E-7, box.minZ + 1.0E-7);
        BlockPos max = BlockPos.containing(box.maxX - 1.0E-7, box.maxY - 1.0E-7, box.maxZ - 1.0E-7);
        if (!level.hasChunksAt(min, max)) return;
        for (BlockPos pos : BlockPos.betweenClosed(min, max)) {
            BlockState state = level.getBlockState(pos);
            if (state.is(Blocks.NETHER_PORTAL)) {
                carrier.handleInsidePortal(pos);
                return;
            }
            if (state.is(Blocks.END_PORTAL) && touches(box, pos, state.getShape(level, pos))) {
                ServerLevel to = level.getServer().getLevel(level.dimension() == Level.END ? Level.OVERWORLD : Level.END);
                if (to != null) carrier.changeDimension(to);
                return;
            }
        }
    }

    private static boolean touches(AABB box, BlockPos pos, VoxelShape shape) {
        return Shapes.joinIsNotEmpty(Shapes.create(box.move(-pos.getX(), -pos.getY(), -pos.getZ())), shape, BooleanOp.AND);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        TRIPS.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        TRIPS.clear();
    }

    public static int brought() {
        return brought;
    }
}
