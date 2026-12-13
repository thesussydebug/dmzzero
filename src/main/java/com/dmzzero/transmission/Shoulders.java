package com.dmzzero.transmission;

import com.dmzzero.DMZZero;
import com.dmzzero.ZeroConfig;
import com.dmzzero.chamber.ChamberTime;
import com.dmzzero.lift.Arenas;
import com.dmzzero.lift.CarrierView;
import com.dmzzero.magic.SpellMath;
import com.dragonminez.common.config.ConfigManager;
import com.dragonminez.common.init.MainSounds;
import com.dragonminez.common.quest.PartyManager;
import com.dragonminez.common.stats.StatsCapability;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.stats.StatsProvider;
import com.dragonminez.common.util.ITTeleportHelper;
import com.dragonminez.common.network.StatsDeltaSync;
import com.dragonminez.server.world.dimension.OtherworldDimension;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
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
public final class Shoulders {
    private static final Map<UUID, Trip> PENDING = new HashMap<>();
    private static List<ServerPlayer> testNear;
    private static boolean arriving;
    private static int brought;
    private static float lastCharged;

    private Shoulders() {
    }

    private record Hold(ServerPlayer who, double dx, double dy, double dz, List<ServerPlayer> riders) {
    }

    private record Trip(List<Hold> holds, float each, List<ServerPlayer> riders) {
    }

    public static void depart(ServerPlayer traveller) {
        PENDING.remove(traveller.getUUID());
        lastCharged = 0;
        List<ServerPlayer> riders = ridersGoing(traveller);
        if (!ZeroConfig.SERVER.shoulder.get()) {
            if (!riders.isEmpty()) PENDING.put(traveller.getUUID(), new Trip(List.of(), 0, riders));
            return;
        }
        double reach = ZeroConfig.SERVER.shoulderReach.get();
        List<ServerPlayer> near = new ArrayList<>(traveller.serverLevel().getEntitiesOfClass(ServerPlayer.class,
                traveller.getBoundingBox().inflate(reach + 1), p -> p != traveller));
        List<ServerPlayer> test = testNear;
        if (test != null) for (ServerPlayer p : test) if (!near.contains(p)) near.add(p);
        List<ShoulderMath.Near> seen = new ArrayList<>();
        for (int i = 0; i < near.size(); i++) {
            ServerPlayer p = near.get(i);
            boolean party = !ZeroConfig.SERVER.shoulderPartyOnly.get() || PartyManager.areInSameParty(traveller, p);
            boolean crouching = ShoulderMath.holdsOn(p.isShiftKeyDown(), p.getAbilities().flying, p.isFallFlying());
            seen.add(new ShoulderMath.Near(i, traveller.distanceTo(p), crouching, party, canGo(traveller, p)));
        }
        List<Integer> picked = ShoulderMath.pick(seen, reach, ZeroConfig.SERVER.shoulderMost.get());
        StatsData data = StatsProvider.get(StatsCapability.INSTANCE, traveller).orElse(null);
        float each = data == null ? 0 : SpellMath.cost(data.getMaxEnergy(), ZeroConfig.SERVER.shoulderKiCost.get());
        int going = data == null ? 0 : traveller.isCreative() ? picked.size()
                : ShoulderMath.affordable(picked.size(), data.getResources().getCurrentEnergy(), each);
        if (going < picked.size()) tell(traveller, "no_ki", "Not enough ki to take everyone along.", false);
        for (int i = going; i < picked.size(); i++) {
            tell(near.get(picked.get(i)), "no_ki_left", "%s didn't have the ki to take you along.", false, traveller.getDisplayName());
        }
        if (going <= 0) {
            if (!riders.isEmpty()) PENDING.put(traveller.getUUID(), new Trip(List.of(), 0, riders));
            return;
        }
        if (!traveller.isCreative() && each > 0) {
            data.getResources().removeEnergy(each * going);
            lastCharged = each * going;
            StatsDeltaSync.markDirty(traveller);
        }
        List<Hold> holds = new ArrayList<>();
        for (int i = 0; i < going; i++) {
            ServerPlayer p = near.get(picked.get(i));
            holds.add(new Hold(p, p.getX() - traveller.getX(), p.getY() - traveller.getY(), p.getZ() - traveller.getZ(), ridersGoing(p)));
            ITTeleportHelper.departVfx(p, MainSounds.TP.get());
        }
        PENDING.put(traveller.getUUID(), new Trip(holds, traveller.isCreative() ? 0 : each, riders));
    }

    public static void arrive(ServerPlayer traveller) {
        Trip trip = PENDING.remove(traveller.getUUID());
        if (trip == null) return;
        arriving = true;
        try {
            land(traveller, trip);
        } finally {
            arriving = false;
        }
    }

    private static void land(ServerPlayer traveller, Trip trip) {
        ServerLevel to = traveller.serverLevel();
        double reach = ZeroConfig.SERVER.shoulderReach.get();
        int came = 0;
        ServerPlayer last = null;
        for (Hold h : trip.holds()) {
            ServerPlayer p = h.who();
            if (p.isRemoved() || !p.isAlive()) continue;
            if (keptInOtherworld(p, to)) {
                refund(traveller, trip.each());
                tell(p, "kept", "The dead can't leave the Otherworld that way.", false);
                continue;
            }
            Vec3 at = traveller.position();
            ShoulderMath.Spot s = ShoulderMath.beside(h.dx(), h.dy(), h.dz(), reach);
            Vec3 spot = at.add(s.x(), 0, s.z());
            if (free(to, p, spot)) at = spot;
            move(p, to, at, traveller.getYRot());
            ITTeleportHelper.arriveVfx(p, MainSounds.TP.get());
            reseat(h.riders(), p, to, true);
            tell(p, "brought", "%s took you along.", true, traveller.getDisplayName());
            last = p;
            came++;
            brought++;
        }
        reseat(trip.riders(), traveller, to, true);
        if (came == 1) tell(traveller, "took_one", "You took %s along.", true, last.getDisplayName());
        else if (came > 1) tell(traveller, "took", "You took %s others along.", true, came);
    }

    private static List<ServerPlayer> ridersGoing(ServerPlayer carrier) {
        List<ServerPlayer> going = new ArrayList<>();
        for (ServerPlayer rider : ridersOf(carrier)) {
            if (mayGo(rider)) going.add(rider);
            else letGo(rider, carrier);
        }
        return going;
    }

    private static List<ServerPlayer> ridersOf(ServerPlayer carrier) {
        return carrier.getPassengers().stream().filter(e -> e instanceof ServerPlayer).map(e -> (ServerPlayer) e).toList();
    }

    private static void letGo(ServerPlayer rider, ServerPlayer carrier) {
        rider.stopRiding();
        tell(rider, "rider_off", "You can't come along, so you got off %s's back.", false, carrier.getDisplayName());
        tell(carrier, "rider_left", "%s can't come along and got off your back.", false, rider.getDisplayName());
    }

    static void reseat(List<ServerPlayer> riders, ServerPlayer carrier, ServerLevel to, boolean transmission) {
        for (ServerPlayer r : riders) {
            if (r.isRemoved() || !r.isAlive() || r.getVehicle() == carrier) continue;
            String why = ShoulderMath.reason(Arenas.holds(r) || Arenas.holds(carrier), keptInOtherworld(r, to), chamberShut(r, to));
            if ("ok".equals(why)) {
                move(r, to, carrier.position(), carrier.getYRot());
                if (r.level() != to) why = "refused";
            }
            if (!"ok".equals(why)) {
                stayBehind(r, carrier, why);
                continue;
            }
            if (transmission) ITTeleportHelper.arriveVfx(r, MainSounds.TP.get());
            seat(r, carrier);
            tell(r, "brought", "%s took you along.", true, carrier.getDisplayName());
        }
    }

    private static boolean chamberShut(ServerPlayer p, ServerLevel to) {
        return to.dimension().equals(ChamberTime.chamber()) && p.level() != to && ChamberTime.timeUp(p);
    }

    private static void stayBehind(ServerPlayer rider, ServerPlayer carrier, String why) {
        tell(rider, "stayed_" + why, stayedText(why), false, carrier.getDisplayName());
        tell(carrier, "left_" + why, leftText(why), false, rider.getDisplayName());
    }

    private static String stayedText(String why) {
        return switch (why) {
            case "arena" -> "You couldn't follow %s: not while one of you is in a duel, a battle or the Null Realm.";
            case "otherworld" -> "You couldn't follow %s: the dead can't leave the Otherworld that way.";
            case "chamber" -> "You couldn't follow %s: your time in the Time Chamber is up.";
            default -> "You couldn't follow %s and stayed behind.";
        };
    }

    private static String leftText(String why) {
        return switch (why) {
            case "arena" -> "%s couldn't follow you: not while one of you is in a duel, a battle or the Null Realm.";
            case "otherworld" -> "%s couldn't follow you: the dead can't leave the Otherworld that way.";
            case "chamber" -> "%s couldn't follow you: their time in the Time Chamber is up.";
            default -> "%s couldn't follow you and stayed behind.";
        };
    }

    private static boolean keptInOtherworld(ServerPlayer p, ServerLevel to) {
        StatsData data = StatsProvider.get(StatsCapability.INSTANCE, p).orElse(null);
        if (data == null || p.level() == to) return false;
        Boolean on = ConfigManager.getServerConfig().getWorldGen().getOtherworldActive();
        return ShoulderMath.keptInOtherworld(on != null && on, data.getStatus().isAlive(), data.getStatus().getTempReturnTimer(),
                p.isCreative() || p.isSpectator(), to.dimension() == OtherworldDimension.OTHERWORLD_KEY);
    }

    private static void refund(ServerPlayer traveller, float each) {
        StatsData data = StatsProvider.get(StatsCapability.INSTANCE, traveller).orElse(null);
        if (data == null || each <= 0) return;
        data.getResources().addEnergy(each);
        lastCharged = Math.max(0, lastCharged - each);
        StatsDeltaSync.markDirty(traveller);
    }

    private static void move(ServerPlayer p, ServerLevel to, Vec3 at, float yaw) {
        if (p.isPassenger()) p.stopRiding();
        if (p instanceof FakePlayer) p.moveTo(at.x, at.y, at.z, yaw, p.getXRot());
        else p.teleportTo(to, at.x, at.y, at.z, yaw, p.getXRot());
        p.fallDistance = 0;
        p.setDeltaMovement(Vec3.ZERO);
    }

    private static void seat(ServerPlayer rider, ServerPlayer carrier) {
        if (!rider.startRiding(carrier, true)) return;
        CarrierView.tell(carrier);
    }

    private static boolean canGo(ServerPlayer traveller, ServerPlayer p) {
        return !p.isPassenger() && p.level() == traveller.level() && mayGo(p);
    }

    private static boolean mayGo(ServerPlayer p) {
        if (!p.isAlive() || p.isSpectator() || p.isSleeping() || Arenas.holds(p)) return false;
        StatsData data = StatsProvider.get(StatsCapability.INSTANCE, p).orElse(null);
        return data == null || !data.getStatus().isStunned();
    }

    private static boolean free(ServerLevel level, ServerPlayer p, Vec3 at) {
        return level.isLoaded(net.minecraft.core.BlockPos.containing(at))
                && level.noCollision(p, p.getDimensions(p.getPose()).makeBoundingBox(at));
    }

    private static void tell(ServerPlayer player, String why, String english, boolean bright, Object... args) {
        player.displayClientMessage(Component.translatableWithFallback("message.dmzzero.shoulder." + why, english, args)
                .withStyle(bright ? ChatFormatting.AQUA : ChatFormatting.GRAY), true);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        PENDING.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        PENDING.clear();
        testNear = null;
    }

    static boolean moving(ServerPlayer p) {
        return arriving || PENDING.containsKey(p.getUUID());
    }

    public static void setTestNear(List<ServerPlayer> near) {
        testNear = near;
    }

    public static int brought() {
        return brought;
    }

    public static float lastCharged() {
        return lastCharged;
    }
}
