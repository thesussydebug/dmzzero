package com.dmzzero.duel;

import com.dmzzero.beam.BeamMath.V;
import com.dmzzero.ChatButtons;
import com.dmzzero.DMZZero;
import com.dmzzero.News;
import com.dmzzero.Spots;
import com.dmzzero.Titles;
import com.dmzzero.ZeroConfig;
import com.dmzzero.flight.FlightImpacts;
import com.dmzzero.form.FightMastery;
import com.dmzzero.fusion.FusionMoments;
import com.dmzzero.heal.WorldHealing;
import com.dmzzero.network.FightMusicS2C;
import com.dmzzero.network.ZeroNetwork;
import com.dmzzero.realm.Battles;
import com.dmzzero.rival.Rivals;
import com.dragonminez.server.world.tournament.Tournament;
import com.dragonminez.server.world.worldboss.WorldBossManager;
import com.dmzzero.status.TickCost;
import com.dragonminez.common.network.NetworkHandler;
import com.dragonminez.common.network.S2C.StatsSyncS2C;
import com.dragonminez.common.stats.StatsCapability;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.stats.character.Cooldowns;
import com.dragonminez.common.config.ConfigManager;
import com.dragonminez.common.quest.PartyManager;
import com.dragonminez.server.events.players.combat.CombatEvent;
import net.minecraft.ChatFormatting;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import com.dragonminez.common.stats.StatsProvider;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID)
public final class Duels {
    private static final int COST = TickCost.id("versus.duels", () -> Duels.ARENAS.size() + Duels.GET_UP.size() + Duels.CHALLENGES.waits());
    private static final int TICKS_PER_MINUTE = 1200;
    private static final int GET_UP_DELAY = 40;
    private static final double HEAL_REACH = 2;
    private static final double ACCEPT_RANGE_FACTOR = 1.5;
    private static final float RECOVERED_HEALTH_SHARE = 0.5f;
    private static final int MAX_RING_PARTICLES = 120;
    private static final int RING_PARTICLES_PER_BLOCK = 3;
    private static final double RING_HEIGHT = 0.3;
    private static final int MAX_CLIMB = 8;
    private static final int EXITS = 8;
    private static final double NEAR = 16;
    private static final DustParticleOptions EDGE = new DustParticleOptions(new Vector3f(1f, 0.55f, 0.1f), 1.6f);
    private static final DuelMath.Challenges CHALLENGES = new DuelMath.Challenges(
            () -> ZeroConfig.SERVER.challengeSeconds.get() * SharedConstants.TICKS_PER_SECOND, () -> ZeroConfig.SERVER.duelDeclineWait.get() * SharedConstants.TICKS_PER_SECOND);
    private static final List<Arena> ARENAS = new ArrayList<>();
    private static final Map<UUID, Long> GET_UP = new HashMap<>();
    private static int finished;
    private static DuelMath.Outcome lastOutcome;

    static final class Arena {
        final DuelMath.Duel duel;
        final ServerLevel level;
        final Vec3 center;
        final double radius;
        ServerPlayer a;
        ServerPlayer b;
        final boolean aFist;
        final boolean bFist;
        final DuelMath.Wall wall = new DuelMath.Wall();
        UUID liftedParty;
        long lastTick;

        Arena(DuelMath.Duel duel, ServerLevel level, Vec3 center, double radius, ServerPlayer a, ServerPlayer b, boolean aFist, boolean bFist) {
            this.duel = duel;
            this.level = level;
            this.center = center;
            this.radius = radius;
            this.a = a;
            this.b = b;
            this.aFist = aFist;
            this.bFist = bFist;
        }

        ServerPlayer of(UUID id) {
            return a.getUUID().equals(id) ? a : b;
        }

        void followRespawned(ServerPlayer was, ServerPlayer respawned) {
            if (a == was) a = respawned;
            if (b == was) b = respawned;
        }
    }

    private Duels() {
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        DuelCommand.register(event.getDispatcher());
    }

    public static String challenge(ServerPlayer from, ServerPlayer to) {
        String refused = refuseChallenge(from, to);
        if (refused != null) return refused;
        CHALLENGES.challenge(from.getUUID(), to.getUUID(), from.server.getTickCount());
        sendChallenge(from, to);
        return "ok";
    }

    private static String refuseChallenge(ServerPlayer from, ServerPlayer to) {
        String toName = to.getGameProfile().getName();
        if (!ZeroConfig.SERVER.duels.get()) return refuse(from, "disabled", "Duels are turned off on this server.");
        if (from == to) return refuse(from, "self", "You can't duel yourself.");
        if (!hasCharacter(from) || !hasCharacter(to)) return refuse(from, "no_character", "Both of you need a character first.");
        if (optedOut(to)) {
            return refuse(from, "opted_out", "%s isn't taking duel challenges.", toName);
        }
        long declinedWait = CHALLENGES.waitLeft(from.getUUID(), to.getUUID(), from.server.getTickCount());
        if (declinedWait > 0) {
            return refuse(from, "declined_wait", "%s turned you down. You can ask again in %s seconds.", toName, Countdown.secondsLeft(declinedWait));
        }
        if (arena(from) != null) return refuse(from, "busy", "You're already in a duel.");
        if (arena(to) != null) return refuse(from, "target_busy", "%s is already in a duel.", toName);
        if (sidelined(from)) return refuseSidelined(from);
        if (elsewhere(from)) return refuse(from, "elsewhere", "You can't duel right now. Finish your other fight first.");
        if (elsewhere(to) || sidelined(to)) return refuse(from, "target_elsewhere", "%s can't duel right now.", toName);
        if (outOfReach(from, to, ZeroConfig.SERVER.challengeRange.get())) return refuse(from, "too_far", "%s is too far away.", toName);
        if (CHALLENGES.pending(from.getUUID(), to.getUUID(), from.server.getTickCount())) {
            return refuse(from, "already_sent", "You already challenged %s. Wait for their answer.", toName);
        }
        return refuseWhileFighting(from);
    }

    private static String refuseWhileFighting(ServerPlayer who) {
        long wait = FightWait.left(who);
        return wait <= 0 ? null : refuse(who, "fought", "You were just in a fight. Try again in %s seconds.", Countdown.secondsLeft(wait));
    }

    private static String refuseSidelined(ServerPlayer who) {
        return refuse(who, "sidelined", "You can't fight as a spectator, or while your fusion partner is in control.");
    }

    private static void sendChallenge(ServerPlayer from, ServerPlayer to) {
        boolean rival = rivals(to, from);
        String name = from.getGameProfile().getName();
        MutableComponent msg = Component.translatableWithFallback(rival ? "message.dmzzero.duel.challenged_rival" : "message.dmzzero.duel.challenged",
                rival ? "Your rival %s challenges you to a duel." : "%s challenges you to a duel.", Component.literal(name).withStyle(ChatFormatting.BOLD))
                .withStyle(ChatFormatting.GOLD);
        msg.append(" ").append(ChatButtons.bold("[Accept]", ChatFormatting.GREEN, "/dmzzero duel accept " + name,
                Component.translatableWithFallback("message.dmzzero.duel.accept_hover", "Fight %s", name)));
        msg.append(" ").append(ChatButtons.bold("[Decline]", ChatFormatting.RED, "/dmzzero duel decline " + name,
                Component.translatableWithFallback("message.dmzzero.duel.decline_hover", "Not now")));
        to.sendSystemMessage(msg);
        to.playNotifySound(SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.PLAYERS, 0.8f, 1.2f);
        from.sendSystemMessage(Component.translatableWithFallback("message.dmzzero.duel.sent", "You challenged %s. They have %s seconds to answer.",
                to.getGameProfile().getName(), ZeroConfig.SERVER.challengeSeconds.get()).withStyle(ChatFormatting.GRAY));
    }

    private static boolean rivals(ServerPlayer a, ServerPlayer b) {
        return Rivals.isRival(a, b.getUUID()) || Rivals.isRival(b, a.getUUID());
    }

    private static boolean outOfReach(ServerPlayer a, ServerPlayer b, double range) {
        return a.level() != b.level() || a.distanceTo(b) > range;
    }

    private static boolean fitInRing(ServerPlayer a, ServerPlayer b) {
        Vec3 gap = a.position().subtract(b.position());
        return DuelMath.bothFit(gap.x, gap.y, gap.z, ZeroConfig.SERVER.duelRadius.get());
    }

    public static boolean elsewhere(ServerPlayer p) {
        StatsData data = stats(p);
        if (!p.isAlive() || data != null && data.getStatus().isKnockedDown()) return true;
        return otherFight(p);
    }

    public static boolean sidelined(ServerPlayer p) {
        return p.isSpectator() || FusionMoments.ridesAlong(p);
    }

    private static boolean otherFight(ServerPlayer p) {
        return Battles.involved(p) || Tournament.Manager.runOf(p) != null || WorldBossManager.activeFor(p) != null;
    }

    public static String accept(ServerPlayer to, ServerPlayer from) {
        long now = to.server.getTickCount();
        if (!CHALLENGES.pending(from.getUUID(), to.getUUID(), now)) return refuseNoChallenge(to, from);
        if (arena(from) != null || arena(to) != null) return refuse(to, "accept_busy", "One of you is already in a duel.");
        if (sidelined(to)) return refuseSidelined(to);
        if (elsewhere(from) || elsewhere(to) || sidelined(from)) return refuse(to, "accept_elsewhere", "One of you is in another fight or down right now.");
        if (outOfReach(from, to, ZeroConfig.SERVER.challengeRange.get() * ACCEPT_RANGE_FACTOR)) {
            return refuse(to, "accept_too_far", "%s is too far away now.", from.getGameProfile().getName());
        }
        if (!fitInRing(from, to)) return refuse(to, "accept_apart", "You're too far apart to fit in the ring. Come closer.");
        String fighting = refuseWhileFighting(to);
        if (fighting != null) return fighting;
        long theirWait = FightWait.left(from);
        if (theirWait > 0) {
            return refuse(to, "accept_fought", "%s was just in a fight. Try again in %s seconds.", from.getGameProfile().getName(), Countdown.secondsLeft(theirWait));
        }
        CHALLENGES.take(from.getUUID(), to.getUUID(), now);
        start(from, to, now);
        return "ok";
    }

    public static String setOptOut(ServerPlayer p, boolean optOut) {
        if (!ZeroConfig.SERVER.duelOptOut.get()) return refuse(p, "opt_out_disabled", "This server doesn't let players turn challenges away.");
        CompoundTag persisted = persisted(p);
        DuelMath.setOptedOut(persisted, optOut);
        savePersisted(p, persisted);
        p.sendSystemMessage((optOut
                ? Component.translatableWithFallback("message.dmzzero.duel.opt_out", "You're turning duel challenges away. /dmzzero duel on takes them again.")
                : Component.translatableWithFallback("message.dmzzero.duel.opt_in", "You're taking duel challenges again."))
                .withStyle(ChatFormatting.GRAY));
        return "ok";
    }

    public static String decline(ServerPlayer to, ServerPlayer from) {
        if (!CHALLENGES.decline(from.getUUID(), to.getUUID(), to.server.getTickCount())) return refuseNoChallenge(to, from);
        from.sendSystemMessage(Component.translatableWithFallback("message.dmzzero.duel.declined", "%s turned down your duel.",
                to.getGameProfile().getName()).withStyle(ChatFormatting.GRAY));
        to.sendSystemMessage(Component.translatableWithFallback("message.dmzzero.duel.you_declined", "Duel declined.").withStyle(ChatFormatting.GRAY));
        return "declined";
    }

    public static String acceptLatest(ServerPlayer to) {
        ServerPlayer from = latestChallenger(to);
        return from == null ? refuseNoneOpen(to) : accept(to, from);
    }

    public static String declineLatest(ServerPlayer to) {
        ServerPlayer from = latestChallenger(to);
        return from == null ? refuseNoneOpen(to) : decline(to, from);
    }

    private static ServerPlayer latestChallenger(ServerPlayer to) {
        UUID from = CHALLENGES.latest(to.getUUID(), to.server.getTickCount());
        return from == null ? null : to.server.getPlayerList().getPlayer(from);
    }

    private static String refuseNoneOpen(ServerPlayer to) {
        return refuse(to, "no_challenge_any", "Nobody has challenged you (or it ran out).");
    }

    private static String refuseNoChallenge(ServerPlayer to, ServerPlayer from) {
        return refuse(to, "no_challenge", "%s hasn't challenged you (or it ran out).", from.getGameProfile().getName());
    }

    private static String refuse(ServerPlayer who, String code, String text, Object... args) {
        who.sendSystemMessage(Component.translatableWithFallback("message.dmzzero.duel." + code, text, args).withStyle(ChatFormatting.RED));
        return code;
    }

    static Arena start(ServerPlayer a, ServerPlayer b, long now) {
        ServerLevel level = a.serverLevel();
        Vec3 center = a.position().add(b.position()).scale(0.5);
        StatsData da = stats(a), db = stats(b);
        boolean aFist = da != null && da.getStatus().isFriendlyFistEnabled();
        boolean bFist = db != null && db.getStatus().isFriendlyFistEnabled();
        boolean rivals = rivals(a, b);
        Arena arena = new Arena(new DuelMath.Duel(a.getUUID(), b.getUUID(), now, ZeroConfig.SERVER.duelMinutes.get() * TICKS_PER_MINUTE,
                        ZeroConfig.SERVER.ringOutSeconds.get() * SharedConstants.TICKS_PER_SECOND),
                level, center, ZeroConfig.SERVER.duelRadius.get(), a, b, aFist, bFist);
        arena.lastTick = now;
        ARENAS.add(arena);
        CHALLENGES.withdraw(a.getUUID());
        CHALLENGES.withdraw(b.getUUID());
        giveFairStart(a, da);
        giveFairStart(b, db);
        if (PartyManager.areInSameParty(a, b)) liftPartyFriendlyFire(arena, a);
        announceStart(arena, rivals);
        DMZZero.LOG.info("Duel started: {} vs {}", a.getGameProfile().getName(), b.getGameProfile().getName());
        return arena;
    }

    private static void liftPartyFriendlyFire(Arena arena, ServerPlayer member) {
        arena.liftedParty = PartyManager.getPartyId(member);
        if (arena.liftedParty != null) PartyLift.lift(member.server, arena.liftedParty);
    }

    private static void announceStart(Arena arena, boolean rivals) {
        Component news = Component.translatableWithFallback(rivals ? "message.dmzzero.duel.begins_rivals" : "message.dmzzero.duel.begins",
                rivals ? "Rivals %s and %s square off in a duel." : "%s and %s square off in a duel.",
                arena.a.getGameProfile().getName(), arena.b.getGameProfile().getName()).withStyle(ChatFormatting.GOLD);
        for (ServerPlayer p : arena.level.players()) if (p == arena.a || p == arena.b || hears(arena, p)) p.sendSystemMessage(news);
    }

    private static void giveFairStart(ServerPlayer p, StatsData data) {
        GET_UP.remove(p.getUUID());
        if (data != null) {
            if (data.getStatus().isKnockedDown()) CombatEvent.releaseKnockdown(p, data);
            data.getResources().setCurrentEnergy(data.getMaxEnergy());
            data.getResources().setCurrentStamina(data.getMaxStamina());
            data.getStatus().setFriendlyFistEnabled(true);
            sync(p);
        }
        p.setHealth(p.getMaxHealth());
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        long start = TickCost.start();
        serverTick(event);
        TickCost.add(COST, start);
    }

    private static void serverTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        tickAll(event.getServer(), event.getServer().getTickCount());
    }

    public static void tickAll(MinecraftServer server, long now) {
        for (Iterator<Arena> it = ARENAS.iterator(); it.hasNext(); ) {
            Arena arena = it.next();
            DuelMath.Outcome o = tick(server, arena, now);
            if (o != null) {
                it.remove();
                end(arena, o, now);
            }
        }
        getUpWhenDue(server, now);
    }

    private static void getUpWhenDue(MinecraftServer server, long now) {
        if (GET_UP.isEmpty()) return;
        GET_UP.entrySet().removeIf(e -> {
            if (now < e.getValue()) return false;
            getUp(server.getPlayerList().getPlayer(e.getKey()));
            return true;
        });
    }

    private static void getUpSoon(ServerPlayer p, long now) {
        GET_UP.put(p.getUUID(), now + GET_UP_DELAY);
    }

    private static void getUp(ServerPlayer p) {
        StatsData data = p != null && p.isAlive() ? stats(p) : null;
        if (data == null || !data.getStatus().isKnockedDown()) return;
        CombatEvent.releaseKnockdown(p, data);
        float recovered = p.getMaxHealth() * RECOVERED_HEALTH_SHARE;
        if (p.getHealth() < recovered) p.setHealth(recovered);
    }

    private static DuelMath.Outcome tick(MinecraftServer server, Arena arena, long now) {
        DuelMath.Duel d = arena.duel;
        arena.lastTick = now;
        guardRing(arena, arena.level.players(), now);
        callCountdown(arena, d.announce(now));
        if ((now - d.start) % SharedConstants.TICKS_PER_SECOND == 0) drawRing(arena);
        DuelMath.Outcome o = d.tick(now, inRing(arena, arena.a), inRing(arena, arena.b), down(arena.a), down(arena.b),
                stays(server, arena.a), stays(server, arena.b));
        if (o == null && d.phase(now) == DuelMath.Phase.FIGHTING) {
            warnOutsideRing(arena.a, d.outside(0, now), d.outsideLimit());
            warnOutsideRing(arena.b, d.outside(1, now), d.outsideLimit());
        }
        return o;
    }

    private static void callCountdown(Arena arena, int call) {
        if (call == Countdown.NOTHING_NEW) return;
        boolean fight = call == Countdown.FIGHT;
        Component title = fight ? Component.translatableWithFallback("title.dmzzero.duel.fight", "Fight!").withStyle(ChatFormatting.RED, ChatFormatting.BOLD)
                : Component.literal(String.valueOf(call)).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD);
        for (ServerPlayer p : List.of(arena.a, arena.b)) {
            Titles.show(p, title, Component.empty(), 0, fight ? 20 : 18, fight ? 10 : 2);
            p.playNotifySound(fight ? SoundEvents.NOTE_BLOCK_BELL.value() : SoundEvents.NOTE_BLOCK_HAT.value(), SoundSource.PLAYERS,
                    fight ? 1.0f : 0.9f, fight ? 0.7f : 1.0f);
            if (fight) ZeroNetwork.send(p, new FightMusicS2C(true));
        }
    }

    private static void guardRing(Arena arena, List<ServerPlayer> players, long now) {
        if (!ZeroConfig.SERVER.duelKeepOut.get()) return;
        int searches = 0;
        for (ServerPlayer p : players) {
            if (!inRing(arena, p)) note(arena, p, now);
            else if (searches < DuelMath.Wall.PER_TICK) searches += guard(arena, p, now);
        }
    }

    private static int guard(Arena arena, ServerPlayer p, long now) {
        if (mayEnter(p) || !arena.wall.due(p.getUUID(), now)) return 0;
        Entity mount = mount(p);
        Vec3 mountSpot = mount == null ? null : exit(arena, p, mount, now);
        Vec3 spot = mountSpot != null ? mountSpot : exit(arena, p, p, now);
        int searches = mount != null && mountSpot == null ? 2 : 1;
        arena.wall.tried(p.getUUID(), now, spot != null);
        if (spot == null) return searches;
        if (mountSpot != null) Spots.moveMount(mount, mountSpot);
        else Spots.move(p, arena.level, spot, p.getYRot());
        p.displayClientMessage(Component.translatableWithFallback("message.dmzzero.duel.keep_out", "%s and %s are dueling. Watch from outside the ring.",
                arena.a.getGameProfile().getName(), arena.b.getGameProfile().getName()).withStyle(ChatFormatting.GRAY), true);
        return searches;
    }

    private static void note(Arena arena, ServerPlayer p, long now) {
        Entity body = mount(p) == null ? p : mount(p);
        if (within(arena, p.level(), p.position(), arena.radius + NEAR)) arena.wall.outside(p.getUUID(), new V(body.getX(), body.getY(), body.getZ()), now);
        else arena.wall.forget(p.getUUID());
    }

    private static boolean mayEnter(ServerPlayer p) {
        return !p.isAlive() || p.isSpectator() || p.isCreative() || p.isSleeping() || inDuel(p) || optedOut(p)
                || p.getVehicle() instanceof Player || otherFight(p);
    }

    private static Entity mount(ServerPlayer p) {
        Entity vehicle = p.getVehicle();
        if (vehicle == null || vehicle.isPassenger() || vehicle instanceof Player) return null;
        for (Entity rider : vehicle.getIndirectPassengers())
            if (rider != p && rider instanceof ServerPlayer other && mayEnter(other)) return null;
        return vehicle;
    }

    private static Vec3 exit(Arena arena, ServerPlayer p, Entity body, long now) {
        boolean flying = body == p ? p.getAbilities().flying || !p.onGround() && FlightImpacts.flySkill(p) : body.isNoGravity();
        V back = arena.wall.back(p.getUUID(), now);
        if (back != null) {
            Vec3 at = new Vec3(back.x(), back.y(), back.z());
            if (open(arena, body, at, flying)) return at;
        }
        return safeExit(arena, p, body, flying);
    }

    private static Vec3 safeExit(Arena arena, ServerPlayer p, Entity body, boolean flying) {
        for (double[] d : DuelMath.exits(body.getX() - arena.center.x, body.getZ() - arena.center.z, arena.radius, EXITS)) {
            for (int i = 0; i <= 2 * MAX_CLIMB; i++) {
                Vec3 at = new Vec3(arena.center.x + d[0], body.getY() + DuelMath.fanOut(i), arena.center.z + d[1]);
                if (open(arena, body, at, flying) && sees(p, at.add(p.position().subtract(body.position())))) return at;
            }
        }
        return null;
    }

    private static boolean open(Arena arena, Entity body, Vec3 at, boolean flying) {
        return Spots.safe(arena.level, body, at, flying) && !inAnyRing(arena.level, at) && ridersFit(arena.level, body, at);
    }

    private static boolean ridersFit(Level level, Entity body, Vec3 at) {
        for (Entity rider : body.getIndirectPassengers())
            if (!Spots.free(level, rider, at.add(rider.position().subtract(body.position())))) return false;
        return true;
    }

    private static boolean inAnyRing(Level level, Vec3 at) {
        for (Arena arena : ARENAS) if (within(arena, level, at, arena.radius)) return true;
        return false;
    }

    private static boolean sees(ServerPlayer p, Vec3 at) {
        Vec3 eye = p.getEyePosition(), to = at.add(0, p.getEyeHeight(), 0);
        return Spots.loaded(p.level(), new AABB(eye, to)) && Spots.clear(p, eye, to);
    }

    private static boolean watching(Arena arena, ServerPlayer p) {
        int range = ZeroConfig.SERVER.duelWatchRange.get();
        return range > 0 && !arena.duel.has(p.getUUID()) && within(arena, p.level(), p.position(), arena.radius + range);
    }

    private static boolean hears(Arena arena, ServerPlayer p) {
        return watching(arena, p) || News.hears(p, arena.center.x, arena.center.y, arena.center.z);
    }

    private static void warnOutsideRing(ServerPlayer p, long outside, int limit) {
        boolean newSecondOutside = outside > 0 && outside % SharedConstants.TICKS_PER_SECOND == 1;
        if (!newSecondOutside) return;
        p.displayClientMessage(Component.translatableWithFallback("message.dmzzero.duel.outside", "Back in the ring! %ss",
                Countdown.secondsLeft(limit - outside)).withStyle(ChatFormatting.RED), true);
    }

    private static void drawRing(Arena arena) {
        int n = (int) Math.min(MAX_RING_PARTICLES, arena.radius * RING_PARTICLES_PER_BLOCK);
        double y = arena.center.y + RING_HEIGHT;
        for (int i = 0; i < n; i++) {
            double ang = Math.PI * 2 * i / n;
            arena.level.sendParticles(EDGE, arena.center.x + Math.cos(ang) * arena.radius, y, arena.center.z + Math.sin(ang) * arena.radius,
                    1, 0, 0.15, 0, 0);
        }
    }

    static boolean inRing(Arena arena, ServerPlayer p) {
        return within(arena, p.level(), p.position(), arena.radius);
    }

    private static boolean within(Arena arena, Level level, Vec3 at, double radius) {
        return level == arena.level && DuelMath.inRing(at.x - arena.center.x, at.y - arena.center.y, at.z - arena.center.z, radius);
    }

    private static boolean down(ServerPlayer p) {
        return !p.isAlive() || knockedDown(p);
    }

    private static boolean knockedDown(ServerPlayer p) {
        StatsData data = stats(p);
        return data != null && data.getStatus().isKnockedDown();
    }

    private static boolean stays(MinecraftServer server, ServerPlayer p) {
        return online(server, p) && !sidelined(p);
    }

    private static boolean online(MinecraftServer server, ServerPlayer p) {
        if (p instanceof FakePlayer) return !p.isRemoved();
        return server.getPlayerList().getPlayer(p.getUUID()) == p;
    }

    static void end(Arena arena, DuelMath.Outcome o, long now) {
        finished++;
        lastOutcome = o;
        restoreFightersAndParty(arena);
        String an = arena.a.getGameProfile().getName(), bn = arena.b.getGameProfile().getName();
        Component news = o.draw() ? endInDraw(arena, o, now) : endInWin(arena, o, now);
        tellBystanders(arena, news.copy().withStyle(ChatFormatting.GOLD));
        DMZZero.LOG.info("Duel ended: {} vs {}, {} ({})", an, bn, o.draw() ? "draw" : arena.of(o.winner()).getGameProfile().getName() + " won", o.reason());
        if (ZeroConfig.SERVER.duelHeals.get()) healRing(arena);
    }

    private static Component endInDraw(Arena arena, DuelMath.Outcome o, long now) {
        record(arena.a, DuelMath.Result.DRAW);
        record(arena.b, DuelMath.Result.DRAW);
        Component title = Component.translatableWithFallback("title.dmzzero.duel.draw", "Draw").withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD);
        Component sub = outcomeLine(o.reason(), null);
        showResultTitle(arena.a, title, sub);
        showResultTitle(arena.b, title, sub);
        Component news = Component.translatableWithFallback("message.dmzzero.duel.news_draw", "%s and %s fought to a draw.",
                arena.a.getGameProfile().getName(), arena.b.getGameProfile().getName());
        if (o.reason() == DuelMath.Reason.KNOCKDOWN) {
            getUpSoon(arena.a, now);
            getUpSoon(arena.b, now);
        }
        return news;
    }

    private static Component endInWin(Arena arena, DuelMath.Outcome o, long now) {
        ServerPlayer winner = arena.of(o.winner()), loser = arena.of(o.loser());
        record(winner, DuelMath.Result.WIN);
        record(loser, DuelMath.Result.LOSS);
        String loserName = loser.getGameProfile().getName();
        showResultTitle(winner, Component.translatableWithFallback("title.dmzzero.duel.won", "Victory").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD),
                outcomeLine(o.reason(), loserName));
        showResultTitle(loser, Component.translatableWithFallback("title.dmzzero.duel.lost", "Defeat").withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD),
                outcomeLine(o.reason(), loserName));
        winner.playNotifySound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.7f, 1.0f);
        Component news = Component.translatableWithFallback("message.dmzzero.duel.news_won", "%s beat %s in a duel.",
                winner.getGameProfile().getName(), loserName);
        if (o.reason() == DuelMath.Reason.KNOCKDOWN) getUpSoon(loser, now);
        if (o.reason() == DuelMath.Reason.KNOCKDOWN || o.reason() == DuelMath.Reason.LEFT_RING) awardRivalWin(winner, loser);
        return news;
    }

    private static void awardRivalWin(ServerPlayer winner, ServerPlayer loser) {
        Rivals.beaten(loser, winner);
        FightMastery.award(winner, FightMastery.Win.DUEL);
    }

    private static void showResultTitle(ServerPlayer p, Component title, Component subtitle) {
        Titles.show(p, title, subtitle, 5, 50, 15);
    }

    private static void tellBystanders(Arena arena, Component line) {
        for (ServerPlayer p : arena.level.players()) {
            if (p != arena.a && p != arena.b && hears(arena, p)) p.sendSystemMessage(line);
        }
    }

    private static void healRing(Arena arena) {
        double reach = arena.radius * HEAL_REACH;
        WorldHealing.hurryWithin(arena.level, p -> DuelMath.inRing(BlockPos.getX(p) + 0.5 - arena.center.x, BlockPos.getY(p) + 0.5 - arena.center.y,
                BlockPos.getZ(p) + 0.5 - arena.center.z, reach));
    }

    private static Component outcomeLine(DuelMath.Reason reason, String loser) {
        return switch (reason) {
            case KNOCKDOWN -> loser == null
                    ? Component.translatableWithFallback("title.dmzzero.duel.both_down", "Both went down")
                    : Component.translatableWithFallback("title.dmzzero.duel.knockdown", "%s went down", loser);
            case LEFT_RING -> loser == null
                    ? Component.translatableWithFallback("title.dmzzero.duel.both_left", "Both left the ring")
                    : Component.translatableWithFallback("title.dmzzero.duel.left_ring", "%s left the ring", loser);
            case LOGGED_OUT -> Component.translatableWithFallback("title.dmzzero.duel.logged_out", "Forfeit");
            case TIME -> Component.translatableWithFallback("title.dmzzero.duel.time", "Time's up");
        };
    }

    private static void restoreFightersAndParty(Arena arena) {
        restoreFriendlyFist(arena.a, arena.aFist);
        restoreFriendlyFist(arena.b, arena.bFist);
        for (ServerPlayer p : List.of(arena.a, arena.b)) ZeroNetwork.send(p, new FightMusicS2C(false));
        if (arena.liftedParty != null) {
            PartyLift.drop(arena.level.getServer(), arena.liftedParty);
            arena.liftedParty = null;
        }
    }

    private static void restoreFriendlyFist(ServerPlayer p, boolean fist) {
        StatsData data = stats(p);
        if (data == null || data.getStatus().isFriendlyFistEnabled() == fist) return;
        data.getStatus().setFriendlyFistEnabled(fist);
        sync(p);
    }

    private static void record(ServerPlayer p, DuelMath.Result result) {
        CompoundTag persisted = persisted(p);
        DuelMath.record(persisted, result);
        savePersisted(p, persisted);
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onAttack(LivingAttackEvent event) {
        if (ARENAS.isEmpty() || event.getEntity().level().isClientSide) return;
        ServerPlayer attacker = Rivals.attacker(event.getSource());
        if (attacker == null || !(event.getEntity() instanceof ServerPlayer victim) || attacker == victim) return;
        Arena victimArena = arena(victim), attackerArena = arena(attacker);
        if (victimArena == null && attackerArena == null) return;
        if (victimArena != null && victimArena == attackerArena) {
            if (victimArena.duel.phase(victimArena.lastTick) == DuelMath.Phase.FIGHTING) return;
            event.setCanceled(true);
            attacker.displayClientMessage(waitForCountdown(), true);
            return;
        }
        event.setCanceled(true);
        attacker.displayClientMessage(keepOutLine(attackerArena, attacker, victim).withStyle(ChatFormatting.GRAY), true);
    }

    private static MutableComponent keepOutLine(Arena attackerArena, ServerPlayer attacker, ServerPlayer victim) {
        if (attackerArena != null) {
            return Component.translatableWithFallback("message.dmzzero.duel.focus", "You're in a duel with %s.",
                    attackerArena.of(attackerArena.duel.other(attacker.getUUID())).getGameProfile().getName());
        }
        return Component.translatableWithFallback("message.dmzzero.duel.stay_out", "%s is in a duel.", victim.getGameProfile().getName());
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onDeath(LivingDeathEvent event) {
        if (event.isCanceled() || !(event.getEntity() instanceof ServerPlayer victim)) return;
        Arena arena = arena(victim);
        if (arena == null) return;
        if (event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        StatsData data = stats(victim);
        if (data == null) return;
        event.setCanceled(true);
        knockDown(victim, data);
        sync(victim);
    }

    public static void knockDown(ServerPlayer victim, StatsData data) {
        victim.setHealth(1f);
        int ticks = ConfigManager.getCombatConfig().getKnockdownDurationSeconds() * SharedConstants.TICKS_PER_SECOND;
        data.getStatus().setKnockedDown(true);
        data.getCooldowns().setCooldown(Cooldowns.KNOCKDOWN_DURATION, ticks);
        data.getCooldowns().setCooldown(Cooldowns.KNOCKDOWN_INVULN, ticks);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p)) return;
        CHALLENGES.forget(p.getUUID());
        forgetWall(p);
        Arena arena = arena(p);
        if (arena != null) forfeitOnLogout(arena, p);
    }

    private static void forfeitOnLogout(Arena arena, ServerPlayer leaver) {
        ARENAS.remove(arena);
        end(arena, new DuelMath.Outcome(arena.duel.other(leaver.getUUID()), leaver.getUUID(), DuelMath.Reason.LOGGED_OUT), leaver.server.getTickCount());
    }

    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone event) {
        if (ARENAS.isEmpty() || !(event.getEntity() instanceof ServerPlayer respawned) || !(event.getOriginal() instanceof ServerPlayer was)) return;
        for (Arena arena : ARENAS) arena.followRespawned(was, respawned);
        forgetWall(respawned);
    }

    private static void forgetWall(ServerPlayer p) {
        for (Arena arena : ARENAS) arena.wall.forget(p.getUUID());
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        callOffDuels(event.getServer());
    }

    private static void callOffDuels(MinecraftServer server) {
        ARENAS.forEach(Duels::restoreFightersAndParty);
        ARENAS.clear();
        GET_UP.keySet().forEach(id -> getUp(server.getPlayerList().getPlayer(id)));
        GET_UP.clear();
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        ARENAS.clear();
        CHALLENGES.clear();
        GET_UP.clear();
    }

    static Arena arena(ServerPlayer p) {
        for (Arena arena : ARENAS) if (arena.duel.has(p.getUUID())) return arena;
        return null;
    }

    public static boolean inDuel(ServerPlayer p) {
        return arena(p) != null;
    }

    public static String opponentName(ServerPlayer p) {
        Arena arena = arena(p);
        if (arena == null) return null;
        return (arena.a == p ? arena.b : arena.a).getGameProfile().getName();
    }

    public static boolean opponents(ServerPlayer a, ServerPlayer b) {
        if (ARENAS.isEmpty() || a == b) return false;
        Arena arena = arena(a);
        return arena != null && arena == arena(b);
    }

    public static void keepOut(List<ServerPlayer> players, long now) {
        for (Arena arena : ARENAS) guardRing(arena, players, now);
    }

    public static boolean watches(ServerPlayer p) {
        for (Arena arena : ARENAS) if (watching(arena, p)) return true;
        return false;
    }

    public static boolean keptApart(ServerPlayer a, ServerPlayer b) {
        return arena(a) != arena(b) || Battles.keptApart(a, b);
    }

    public static boolean countingDown(ServerPlayer a, ServerPlayer b) {
        Arena arena = arena(a);
        if (arena != null && arena == arena(b)) return arena.duel.phase(arena.lastTick) != DuelMath.Phase.FIGHTING;
        return Battles.countingDown(a, b);
    }

    public static MutableComponent apartLine(ServerPlayer from, ServerPlayer to) {
        Arena mine = arena(from);
        return mine != arena(to) ? keepOutLine(mine, from, to) : Battles.apartLine(from, to);
    }

    public static Component waitForCountdown() {
        return Component.translatableWithFallback("message.dmzzero.battle.countdown", "Wait for the countdown.").withStyle(ChatFormatting.GRAY);
    }

    public static void stop(ServerPlayer p) {
        Arena arena = arena(p);
        if (arena == null) return;
        ARENAS.remove(arena);
        end(arena, new DuelMath.Outcome(null, null, DuelMath.Reason.TIME), p.server.getTickCount());
    }

    public static void forgetChallenges() {
        CHALLENGES.clear();
    }

    public static int[] score(ServerPlayer p) {
        return DuelMath.score(persisted(p));
    }

    private static CompoundTag persisted(ServerPlayer p) {
        return p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
    }

    private static boolean optedOut(ServerPlayer p) {
        return ZeroConfig.SERVER.duelOptOut.get() && DuelMath.optedOut(persisted(p));
    }

    private static void savePersisted(ServerPlayer p, CompoundTag persisted) {
        p.getPersistentData().put(Player.PERSISTED_NBT_TAG, persisted);
    }

    private static boolean hasCharacter(ServerPlayer p) {
        StatsData data = stats(p);
        return data != null && data.getStatus().isHasCreatedCharacter();
    }

    private static StatsData stats(ServerPlayer p) {
        return StatsProvider.get(StatsCapability.INSTANCE, p).orElse(null);
    }

    private static void sync(ServerPlayer p) {
        if (p.connection != null) NetworkHandler.sendToTrackingEntityAndSelf(new StatsSyncS2C(p), p);
    }

    public static int finished() {
        return finished;
    }

    public static DuelMath.Outcome lastOutcome() {
        return lastOutcome;
    }
}
