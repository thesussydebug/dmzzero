package com.dmzzero.realm;

import com.dmzzero.ChatButtons;
import com.dmzzero.DMZZero;
import com.dmzzero.Titles;
import com.dmzzero.ZeroConfig;
import com.dmzzero.duel.Countdown;
import com.dmzzero.duel.Duels;
import com.dmzzero.duel.FightWait;
import com.dmzzero.duel.PartyLift;
import com.dmzzero.form.FightMastery;
import com.dmzzero.fusion.FusionMoments;
import com.dmzzero.network.FightMusicS2C;
import com.dmzzero.network.ZeroNetwork;
import com.dmzzero.realm.BattleMath.Fight;
import com.dmzzero.realm.BattleMath.Join;
import com.dmzzero.realm.BattleMath.Lobby;
import com.dmzzero.realm.BattleMath.Out;
import com.dmzzero.realm.BattleMath.Result;
import com.dmzzero.realm.BattleMath.Spot;
import com.dmzzero.rival.Rivals;
import com.dmzzero.status.TickCost;
import com.dragonminez.common.network.NetworkHandler;
import com.dragonminez.common.network.S2C.StatsSyncS2C;
import com.dragonminez.common.quest.PartyManager;
import com.dragonminez.common.stats.StatsCapability;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.stats.StatsProvider;
import com.dragonminez.server.events.players.combat.CombatEvent;
import com.dragonminez.server.world.tournament.Tournament;
import com.dragonminez.server.world.worldboss.WorldBossManager;
import net.minecraft.ChatFormatting;
import net.minecraft.SharedConstants;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID)
public final class Battles {
    private static final int COST = TickCost.id("versus.battles", () -> Battles.BATTLES.size() + Battles.LAST_HIT.size());
    private static final int TICKS_PER_MINUTE = 1200;
    private static final int TO_STANDS_DELAY = 20;
    private static final int RETURN_DELAY = 100;
    private static final int RING_OUT_CREDIT_WINDOW = 100;
    private static final long KNOCKDOWN_CREDIT_WINDOW = Long.MAX_VALUE;
    private static final int NO_SLOT = -1;
    private static final long NOT_ENDED = -1;
    private static final int MIN_PARTY = 2;
    private static final float RECOVERED_HEALTH_SHARE = 0.5f;
    private static final double STANDS_SCATTER = 4;
    private static final float STANDS_PITCH = 10f;
    private static final String FLY_SKILL = "fly";
    private static final List<Battle> BATTLES = new ArrayList<>();
    private static final Map<UUID, Hit> LAST_HIT = new HashMap<>();
    private static final Map<UUID, ServerPlayer> TEST_PLAYERS = new HashMap<>();
    private static final Map<UUID, Long> CALLED_OFF = new HashMap<>();
    private static Lobby lobby;
    private static int preloadedSlot = NO_SLOT;
    private static int preloadedRadius;
    private static Result lastResult;
    private static String lastElimination = "";

    private record Hit(UUID by, long at) {
    }

    static final class Battle {
        final Fight fight;
        final int slot;
        final int radius;
        final ServerLevel level;
        final Map<UUID, ServerPlayer> players = new LinkedHashMap<>();
        final Map<UUID, Boolean> fist = new HashMap<>();
        final Set<UUID> lifted = new HashSet<>();
        final Map<UUID, Long> toStands = new HashMap<>();
        final Set<UUID> home = new HashSet<>();
        long endedAt = NOT_ENDED;

        Battle(Fight fight, int slot, int radius, ServerLevel level) {
            this.fight = fight;
            this.slot = slot;
            this.radius = radius;
            this.level = level;
        }

        boolean holds(UUID id) {
            return fight.has(id) && !home.contains(id);
        }

        boolean ended() {
            return endedAt >= 0;
        }

        boolean stillFighting(UUID id) {
            return !ended() && fight.standing(id);
        }

        String name(UUID id) {
            ServerPlayer p = players.get(id);
            return p == null ? "?" : p.getGameProfile().getName();
        }
    }

    private Battles() {
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        BattleCommand.register(event.getDispatcher());
    }

    public static String open(ServerPlayer p) {
        String refused = refuseToOpen(p);
        if (refused != null) return refused;
        lobby = new Lobby(p.getUUID(), p.server.getTickCount(), ZeroConfig.SERVER.battleJoinSeconds.get() * SharedConstants.TICKS_PER_SECOND,
                ZeroConfig.SERVER.battleMaxFighters.get());
        preloadStage(p.server);
        announceOpened(p);
        return "ok";
    }

    private static String refuseToOpen(ServerPlayer p) {
        if (!ZeroConfig.SERVER.battles.get()) return refuse(p, "disabled", "Battles are turned off on this server.");
        if (NullRealm.level(p.server) == null) return refuse(p, "no_realm", "The Null Realm isn't loaded on this server.");
        long now = p.server.getTickCount();
        if (lobbyOpen(now)) {
            return lobby.has(p.getUUID()) ? refuseAlreadyIn(p)
                    : refuse(p, "already_open", "A battle is already open. Join it with /dmzzero battle join.");
        }
        Long calledOffWait = callOffWaitLeft(p, now);
        if (calledOffWait != null) {
            return refuse(p, "wait", "You called your last battle off. You can open another in %s seconds.", Countdown.secondsLeft(calledOffWait));
        }
        return refuseIfIneligible(p);
    }

    private static Long callOffWaitLeft(ServerPlayer opener, long now) {
        int wait = ZeroConfig.SERVER.battleJoinSeconds.get() * SharedConstants.TICKS_PER_SECOND;
        CALLED_OFF.values().removeIf(at -> now - at >= wait);
        Long calledOffAt = CALLED_OFF.get(opener.getUUID());
        return calledOffAt == null ? null : wait - (now - calledOffAt);
    }

    private static void preloadStage(MinecraftServer server) {
        releaseStage(server);
        preloadedSlot = freeSlot();
        preloadedRadius = ZeroConfig.SERVER.stageRadius.get();
        NullRealm.preload(NullRealm.level(server), preloadedSlot, preloadedRadius);
    }

    private static void announceOpened(ServerPlayer opener) {
        String name = opener.getGameProfile().getName();
        MutableComponent news = Component.translatableWithFallback("message.dmzzero.battle.opened",
                "%s opened a free-for-all in the Null Realm.", Component.literal(name).withStyle(ChatFormatting.BOLD)).withStyle(ChatFormatting.GOLD);
        news.append(" ").append(ChatButtons.bold("[Join]", ChatFormatting.GREEN, "/dmzzero battle join",
                Component.translatableWithFallback("message.dmzzero.battle.join_hover", "Fight in %s's battle", name)));
        for (ServerPlayer o : audience(opener)) {
            if (o == opener) continue;
            o.sendSystemMessage(news);
            o.playNotifySound(SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.PLAYERS, 0.8f, 1.0f);
        }
        opener.sendSystemMessage(Component.translatableWithFallback("message.dmzzero.battle.you_opened",
                "You opened a battle. It starts in %s seconds, or sooner if you start it once someone joins.",
                ZeroConfig.SERVER.battleJoinSeconds.get()).withStyle(ChatFormatting.GRAY));
        DMZZero.LOG.info("{} opened a Null Realm battle", name);
    }

    public static String join(ServerPlayer p) {
        long now = p.server.getTickCount();
        if (!lobbyOpen(now)) return refuseNoBattle(p);
        if (lobby.has(p.getUUID())) return refuseAlreadyIn(p);
        String ineligible = refuseIfIneligible(p);
        if (ineligible != null) return ineligible;
        Join joined = lobby.join(p.getUUID(), now);
        if (joined == Join.FULL) return refuse(p, "full", "That battle is full.");
        if (joined != Join.OK) return refuseNoBattle(p);
        announceJoined(p);
        return "ok";
    }

    private static void announceJoined(ServerPlayer p) {
        Component line = Component.translatableWithFallback("message.dmzzero.battle.joined", "%s joined the battle (%s/%s).",
                p.getGameProfile().getName(), lobby.size(), ZeroConfig.SERVER.battleMaxFighters.get()).withStyle(ChatFormatting.GOLD);
        for (UUID id : lobby.fighters()) {
            ServerPlayer o = find(p.server, id);
            if (o == null) continue;
            o.sendSystemMessage(id.equals(lobby.opener) ? withStartButton(line) : line);
        }
    }

    private static Component withStartButton(Component line) {
        return line.copy().append(" ").append(ChatButtons.bold("[Start now]", ChatFormatting.GREEN, "/dmzzero battle start",
                Component.translatableWithFallback("message.dmzzero.battle.start_hover", "Start with who's here")));
    }

    public static String startNow(ServerPlayer p) {
        long now = p.server.getTickCount();
        if (!lobbyOpen(now)) return refuse(p, "none_to_start", "There's no open battle to start.");
        if (!lobby.opener.equals(p.getUUID())) return refuse(p, "not_opener", "Only whoever opened the battle can start it.");
        if (!lobby.canStart()) return refuse(p, "not_enough", "You need at least one other fighter.");
        return begin(p.server, now) != null ? "ok" : "cancelled";
    }

    public static String leave(ServerPlayer p) {
        if (inLobby(p)) {
            leaveLobby(p);
            return "ok";
        }
        Battle b = battleOf(p);
        if (b == null) return refuse(p, "not_in", "You're not in a battle.");
        if (FusionMoments.ridesAlong(p)) return refuse(p, "fused", "You go where your fusion partner goes. Leave once you're apart.");
        if (b.stillFighting(p.getUUID())) eliminate(b, p.getUUID(), p, Out.FORFEIT, null, p.server.getTickCount());
        goHome(b, p);
        return "ok";
    }

    private static void leaveLobby(ServerPlayer p) {
        if (p.getUUID().equals(lobby.opener)) {
            callOff(p, Component.translatableWithFallback("message.dmzzero.battle.called_off", "%s called the battle off.",
                    p.getGameProfile().getName()));
            return;
        }
        lobby.leave(p.getUUID());
        p.sendSystemMessage(Component.translatableWithFallback("message.dmzzero.battle.you_left", "You left the battle.").withStyle(ChatFormatting.GRAY));
    }

    private static void callOff(ServerPlayer opener, Component why) {
        CALLED_OFF.put(opener.getUUID(), (long) opener.server.getTickCount());
        cancelLobby(opener.server, why);
    }

    private static void cancelLobby(MinecraftServer server, Component why) {
        Lobby cancelled = lobby;
        lobby = null;
        releaseStage(server);
        if (cancelled == null) return;
        for (UUID id : cancelled.fighters()) {
            ServerPlayer o = find(server, id);
            if (o != null) o.sendSystemMessage(why.copy().withStyle(ChatFormatting.GRAY));
        }
    }

    static Battle begin(MinecraftServer server, long now) {
        Battle b = start(server, now);
        boolean tookPreloadedStage = b != null && b.slot == preloadedSlot && b.radius == preloadedRadius;
        if (!tookPreloadedStage) releaseStage(server);
        preloadedSlot = NO_SLOT;
        if (b != null) holdStage(b);
        return b;
    }

    private static void holdStage(Battle b) {
        NullRealm.preload(b.level, b.slot, b.radius);
    }

    private static void releaseStage(MinecraftServer server) {
        ServerLevel realm = NullRealm.level(server);
        if (preloadedSlot != NO_SLOT && realm != null) NullRealm.release(realm, preloadedSlot, preloadedRadius);
        preloadedSlot = NO_SLOT;
    }

    private static int freeSlot() {
        Set<Integer> used = new HashSet<>();
        for (Battle b : BATTLES) used.add(b.slot);
        return BattleMath.slot(used);
    }

    private static Battle start(MinecraftServer server, long now) {
        Lobby started = lobby;
        lobby = null;
        if (started == null) return null;
        List<ServerPlayer> fighters = eligibleFighters(server, started);
        ServerLevel realm = NullRealm.level(server);
        if (fighters.size() < BattleMath.MIN_FIGHTERS || realm == null) {
            Component off = Component.translatableWithFallback("message.dmzzero.battle.too_few",
                    "Not enough fighters made it, so the battle is off.").withStyle(ChatFormatting.GRAY);
            for (UUID id : started.fighters()) {
                ServerPlayer p = find(server, id);
                if (p != null) p.sendSystemMessage(off);
            }
            return null;
        }
        tellLeftOut(server, started, fighters);
        int slot = freeSlot();
        int radius = ZeroConfig.SERVER.stageRadius.get();
        NullRealm.build(realm, slot, radius);
        List<UUID> ids = new ArrayList<>();
        for (ServerPlayer p : fighters) ids.add(p.getUUID());
        Battle b = new Battle(new Fight(ids, now, ZeroConfig.SERVER.battleMinutes.get() * TICKS_PER_MINUTE), slot, radius, realm);
        Map<UUID, Integer> partySizes = enterStage(b, fighters);
        liftPartyFire(server, b, partySizes);
        BATTLES.add(b);
        Component rules = Component.translatableWithFallback("message.dmzzero.battle.rules",
                "Free-for-all, %s fighters. Last one standing wins. No flying, and don't fall off the stage.", fighters.size()).withStyle(ChatFormatting.GOLD);
        for (ServerPlayer p : fighters) p.sendSystemMessage(rules);
        DMZZero.LOG.info("Null Realm battle started in slot {} with {} fighters", slot, fighters.size());
        return b;
    }

    private static List<ServerPlayer> eligibleFighters(MinecraftServer server, Lobby started) {
        List<ServerPlayer> fighters = new ArrayList<>();
        for (UUID id : started.fighters()) {
            ServerPlayer p = find(server, id);
            if (p != null && leftOutBecause(p) == null) fighters.add(p);
        }
        return fighters;
    }

    private static void tellLeftOut(MinecraftServer server, Lobby started, List<ServerPlayer> fighters) {
        for (UUID id : started.fighters()) {
            ServerPlayer p = find(server, id);
            String why = p == null || fighters.contains(p) ? null : leftOutBecause(p);
            if (why == null) continue;
            p.sendSystemMessage(Component.translatableWithFallback("message.dmzzero.battle.left_out", "The battle started without you: %s",
                    Component.translatableWithFallback("message.dmzzero.battle." + why, reasonText(why))).withStyle(ChatFormatting.GRAY));
        }
    }

    private static Map<UUID, Integer> enterStage(Battle b, List<ServerPlayer> fighters) {
        List<Spot> spots = BattleMath.spread(fighters.size(), b.radius);
        Vec3 center = NullRealm.center(b.slot);
        Map<UUID, Integer> partySizes = new HashMap<>();
        for (int i = 0; i < fighters.size(); i++) {
            ServerPlayer p = fighters.get(i);
            enterStage(b, p, spots.get(i), center);
            UUID party = PartyManager.getPartyId(p);
            if (party != null) partySizes.merge(party, 1, Integer::sum);
        }
        return partySizes;
    }

    private static void enterStage(Battle b, ServerPlayer p, Spot spot, Vec3 center) {
        StatsData d = stats(p);
        boolean flying = d != null && d.getSkills().isSkillActive(FLY_SKILL);
        NullRealm.saveReturn(p, flying);
        ServerPlayer partner = fusionPartner(p);
        if (partner != null) NullRealm.saveReturn(partner, p, flying);
        b.fist.put(p.getUUID(), d != null && d.getStatus().isFriendlyFistEnabled());
        b.players.put(p.getUUID(), p);
        LAST_HIT.remove(p.getUUID());
        prepareToFight(p, d);
        NullRealm.place(p, b.level, center.x + spot.x(), center.y, center.z + spot.z(), spot.yaw(), 0f);
        p.fallDistance = 0;
    }

    private static ServerPlayer fusionPartner(ServerPlayer leader) {
        StatsData d = stats(leader);
        return d == null || !d.getStatus().isFused() || !d.getStatus().isFusionLeader() ? null : FusionMoments.partnerOf(leader, d);
    }

    private static void forgetPartnerReturn(Battle b, ServerPlayer p) {
        ServerPlayer partner = fusionPartner(p);
        if (partner != null && !b.fight.has(partner.getUUID())) NullRealm.clearReturn(partner);
    }

    private static void liftPartyFire(MinecraftServer server, Battle b, Map<UUID, Integer> partySizes) {
        for (Map.Entry<UUID, Integer> e : partySizes.entrySet()) {
            if (e.getValue() < MIN_PARTY) continue;
            PartyLift.lift(server, e.getKey());
            b.lifted.add(e.getKey());
        }
    }

    private static void dropPartyLifts(MinecraftServer server, Battle b) {
        for (UUID party : b.lifted) PartyLift.drop(server, party);
        b.lifted.clear();
    }

    private static void prepareToFight(ServerPlayer p, StatsData data) {
        if (data != null) {
            if (data.getStatus().isKnockedDown()) CombatEvent.releaseKnockdown(p, data);
            data.getResources().setCurrentEnergy(data.getMaxEnergy());
            data.getResources().setCurrentStamina(data.getMaxStamina());
            data.getStatus().setFriendlyFistEnabled(true);
            data.getSkills().setSkillActive(FLY_SKILL, false);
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
        closeExpiredLobby(server, now);
        for (Iterator<Battle> it = BATTLES.iterator(); it.hasNext(); ) {
            Battle b = it.next();
            sendLeaversHome(server, b);
            if (!b.ended()) {
                tick(server, b, now);
                continue;
            }
            seatInStands(server, b, now);
            if (now - b.endedAt >= RETURN_DELAY) {
                finish(server, b);
                it.remove();
            }
        }
    }

    private static void closeExpiredLobby(MinecraftServer server, long now) {
        if (lobby == null || !lobby.expired(now)) return;
        if (lobby.canStart()) begin(server, now);
        else cancelLobby(server, Component.translatableWithFallback("message.dmzzero.battle.nobody_came",
                "Nobody else joined, so the battle is off."));
    }

    private static void tick(MinecraftServer server, Battle b, long now) {
        callCountdown(server, b, now);
        for (UUID id : b.fight.standing()) eliminateIfOut(server, b, id, now);
        seatInStands(server, b, now);
        if (b.fight.fighting(now) && now % SharedConstants.TICKS_PER_SECOND == 0) showFightersLeft(server, b);
        Result r = b.fight.result(now);
        if (r != null) end(server, b, r, now);
    }

    private static void callCountdown(MinecraftServer server, Battle b, long now) {
        int call = b.fight.countdown().announce(now);
        if (call == Countdown.NOTHING_NEW) return;
        boolean fight = call == Countdown.FIGHT;
        Component title = fight ? Component.translatableWithFallback("title.dmzzero.duel.fight", "Fight!").withStyle(ChatFormatting.RED, ChatFormatting.BOLD)
                : Component.literal(String.valueOf(call)).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD);
        for (ServerPlayer p : online(server, b, b.fight.standing())) {
            Titles.show(p, title, Component.empty(), 0, fight ? 20 : 18, fight ? 10 : 2);
            p.playNotifySound(fight ? SoundEvents.NOTE_BLOCK_BELL.value() : SoundEvents.NOTE_BLOCK_HAT.value(), SoundSource.PLAYERS, 1.0f, fight ? 0.7f : 1.0f);
            if (fight) ZeroNetwork.send(p, new FightMusicS2C(true));
        }
    }

    private static void eliminateIfOut(MinecraftServer server, Battle b, UUID id, long now) {
        ServerPlayer p = find(server, id);
        if (p == null) eliminate(b, id, null, Out.LOGGED_OUT, null, now);
        else if (!p.isAlive()) eliminate(b, id, null, Out.KNOCKDOWN, lastHitterWithin(id, now, KNOCKDOWN_CREDIT_WINDOW), now);
        else if (p.level() != b.level) eliminate(b, id, p, Out.LEFT, null, now);
        else if (Duels.sidelined(p)) eliminate(b, id, p, Out.SIDELINED, null, now);
        else if (BattleMath.ringOut(p.getY(), NullRealm.STAND_Y)) eliminate(b, id, p, Out.RING_OUT, lastHitterWithin(id, now, RING_OUT_CREDIT_WINDOW), now);
        else if (b.fight.fighting(now) && knockedDown(p)) eliminate(b, id, p, Out.KNOCKDOWN, lastHitterWithin(id, now, KNOCKDOWN_CREDIT_WINDOW), now);
    }

    private static void showFightersLeft(MinecraftServer server, Battle b) {
        Component bar = Component.translatableWithFallback("message.dmzzero.battle.left", "%s left", b.fight.standing().size()).withStyle(ChatFormatting.GOLD);
        for (ServerPlayer p : online(server, b, b.fight.standing())) p.displayClientMessage(bar, true);
    }

    private static void sendLeaversHome(MinecraftServer server, Battle b) {
        for (UUID id : b.fight.fighters()) {
            if (b.fight.standing(id) || b.home.contains(id)) continue;
            ServerPlayer p = find(server, id);
            if (p != null && p.isAlive() && p.level() != b.level) goHome(b, p);
        }
    }

    private static void seatInStands(MinecraftServer server, Battle b, long now) {
        for (Iterator<Map.Entry<UUID, Long>> it = b.toStands.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<UUID, Long> due = it.next();
            ServerPlayer p = find(server, due.getKey());
            if (now < due.getValue() || p != null && Duels.sidelined(p)) continue;
            it.remove();
            if (p != null && p.level() == b.level) seatInStands(b, p);
        }
    }

    private static UUID lastHitterWithin(UUID victim, long now, long window) {
        Hit h = LAST_HIT.get(victim);
        return h != null && now - h.at <= window ? h.by : null;
    }

    private static void eliminate(Battle b, UUID id, ServerPlayer p, Out reason, UUID by, long now) {
        if (!b.fight.eliminate(id, reason, by)) return;
        announceOut(b, id, reason);
        if (p == null) return;
        switch (reason) {
            case KNOCKDOWN, RING_OUT -> sendToStandsSoon(b, id, p, now);
            case LEFT -> {
                restore(b, p);
                NullRealm.clearReturn(p);
                forgetPartnerReturn(b, p);
                b.home.add(id);
            }
            case SIDELINED -> b.toStands.put(id, now);
            default -> {
            }
        }
        if (reason == Out.RING_OUT) creditRingOut(b, id, p);
    }

    private static void announceOut(Battle b, UUID id, Out reason) {
        UUID by = b.fight.by(id);
        Component line = outLine(reason, b.name(id), by != null ? b.name(by) : null);
        lastElimination = line.getString();
        for (ServerPlayer o : online(b.level.getServer(), b, b.fight.fighters())) {
            if (o.level() == b.level) o.sendSystemMessage(line);
        }
    }

    private static void sendToStandsSoon(Battle b, UUID id, ServerPlayer p, long now) {
        b.toStands.put(id, now + TO_STANDS_DELAY);
        Titles.show(p, Component.translatableWithFallback("title.dmzzero.battle.out", "Out!").withStyle(ChatFormatting.RED, ChatFormatting.BOLD),
                Component.translatableWithFallback("title.dmzzero.battle.watch", "Watch from the stands"), 0, 30, 10);
    }

    private static void creditRingOut(Battle b, UUID id, ServerPlayer p) {
        UUID by = b.fight.by(id);
        if (by == null) return;
        ServerPlayer winner = find(b.level.getServer(), by);
        if (winner != null) Rivals.beaten(p, winner);
    }

    private static Component outLine(Out reason, String name, String by) {
        MutableComponent line = switch (reason) {
            case KNOCKDOWN -> by != null
                    ? Component.translatableWithFallback("message.dmzzero.battle.out_knockdown_by", "%s is out: knocked down by %s.", name, by)
                    : Component.translatableWithFallback("message.dmzzero.battle.out_knockdown", "%s is out: knocked down.", name);
            case RING_OUT -> by != null
                    ? Component.translatableWithFallback("message.dmzzero.battle.out_ring_by", "%s is out: ring-out by %s.", name, by)
                    : Component.translatableWithFallback("message.dmzzero.battle.out_fell", "%s is out: fell off the stage.", name);
            case LEFT -> Component.translatableWithFallback("message.dmzzero.battle.out_left", "%s is out: left the Null Realm.", name);
            case LOGGED_OUT -> Component.translatableWithFallback("message.dmzzero.battle.out_logged", "%s is out: logged out.", name);
            case FORFEIT -> Component.translatableWithFallback("message.dmzzero.battle.out_forfeit", "%s is out: forfeited.", name);
            case SIDELINED -> Component.translatableWithFallback("message.dmzzero.battle.out_sidelined", "%s is out: no longer fighting.", name);
        };
        return line.withStyle(ChatFormatting.YELLOW);
    }

    private static void seatInStands(Battle b, ServerPlayer p) {
        if (!p.isAlive()) return;
        StatsData d = stats(p);
        if (d != null && d.getStatus().isKnockedDown()) {
            CombatEvent.releaseKnockdown(p, d);
            sync(p);
        }
        raiseToRecoveredHealth(p);
        Vec3 stands = NullRealm.stands(b.slot, b.radius);
        double ox = (p.getRandom().nextDouble() - 0.5) * STANDS_SCATTER, oz = (p.getRandom().nextDouble() - 0.5) * STANDS_SCATTER;
        NullRealm.place(p, b.level, stands.x + ox, stands.y, stands.z + oz, 0f, STANDS_PITCH);
        p.fallDistance = 0;
    }

    static void catchFall(ServerPlayer p) {
        Battle b = battleOf(p);
        if (b == null || b.stillFighting(p.getUUID())) return;
        seatInStands(b, p);
    }

    private static void end(MinecraftServer server, Battle b, Result r, long now) {
        b.endedAt = now;
        lastResult = r;
        for (UUID id : b.fight.fighters()) {
            ServerPlayer p = find(server, id);
            if (p != null) wrapUp(b, r, id, p);
        }
        MutableComponent summary = summary(b, r);
        for (ServerPlayer p : online(server, b, b.fight.fighters())) p.sendSystemMessage(summary);
        DMZZero.LOG.info("Null Realm battle in slot {} ended: {}", b.slot, summary.getString());
    }

    private static void wrapUp(Battle b, Result r, UUID id, ServerPlayer p) {
        NullRealm.preloadHome(p);
        ZeroNetwork.send(p, new FightMusicS2C(false));
        boolean won = id.equals(r.winner());
        record(p, won, b.fight.kos(id));
        if (won) celebrateWin(b, id, p);
        else showOutcome(b, r, id, p);
    }

    private static void celebrateWin(Battle b, UUID id, ServerPlayer p) {
        int kos = b.fight.kos(id);
        if (wonByFighting(b, kos)) FightMastery.award(p, FightMastery.Win.BATTLE);
        showResultTitle(p, Component.translatableWithFallback("title.dmzzero.battle.won", "Last One Standing").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD),
                Component.translatableWithFallback("title.dmzzero.battle.kos", "%s knockouts", kos));
        p.playNotifySound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.7f, 1.0f);
    }

    private static boolean wonByFighting(Battle b, int kos) {
        return b.fight.fighters().size() >= 2 && kos > 0;
    }

    private static void showOutcome(Battle b, Result r, UUID id, ServerPlayer p) {
        if (r.timeUp() && r.survivors().contains(id)) {
            showResultTitle(p, Component.translatableWithFallback("title.dmzzero.battle.time", "Time's Up").withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD),
                    Component.translatableWithFallback("title.dmzzero.battle.draw_standing", "Draw · %s still standing", r.survivors().size()));
        } else if (r.draw() && r.survivors().isEmpty()) {
            showResultTitle(p, Component.translatableWithFallback("title.dmzzero.duel.draw", "Draw").withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD),
                    Component.translatableWithFallback("title.dmzzero.battle.all_down", "Everyone went down"));
        } else {
            showResultTitle(p, Component.translatableWithFallback("title.dmzzero.battle.over", "Battle Over").withStyle(ChatFormatting.GRAY, ChatFormatting.BOLD),
                    Component.translatableWithFallback("title.dmzzero.battle.place", "%s of %s", BattleMath.ordinal(b.fight.place(id)), b.fight.fighters().size()));
        }
    }

    private static void showResultTitle(ServerPlayer p, Component title, Component subtitle) {
        Titles.show(p, title, subtitle, 5, 60, 15);
    }

    private static MutableComponent summary(Battle b, Result r) {
        MutableComponent summary;
        if (r.winner() != null) {
            summary = Component.translatableWithFallback("message.dmzzero.battle.summary_won", "%s is the last one standing, with %s knockouts.",
                    b.name(r.winner()), b.fight.kos(r.winner()));
        } else if (r.timeUp()) {
            List<String> names = new ArrayList<>();
            for (UUID id : r.survivors()) names.add(b.name(id));
            summary = Component.translatableWithFallback("message.dmzzero.battle.summary_time", "Time's up. Still standing: %s.", String.join(", ", names));
        } else {
            summary = Component.translatableWithFallback("message.dmzzero.battle.summary_all_down", "Everyone went down at once. It's a draw.");
        }
        summary.withStyle(ChatFormatting.GOLD).append(" ").append(Component.translatableWithFallback("message.dmzzero.battle.heading_home",
                "Everyone heads home in %s seconds.", RETURN_DELAY / SharedConstants.TICKS_PER_SECOND).withStyle(ChatFormatting.GRAY));
        return summary;
    }

    private static void finish(MinecraftServer server, Battle b) {
        for (UUID id : b.fight.fighters()) {
            LAST_HIT.remove(id);
            if (b.home.contains(id)) continue;
            ServerPlayer p = find(server, id);
            if (p != null) goHome(b, p);
        }
        dropPartyLifts(server, b);
        NullRealm.release(b.level, b.slot, b.radius);
    }

    private static void goHome(Battle b, ServerPlayer p) {
        restore(b, p);
        if (NullRealm.in(p)) NullRealm.sendHome(p);
        else NullRealm.clearReturn(p);
        forgetPartnerReturn(b, p);
        b.home.add(p.getUUID());
    }

    private static void restore(Battle b, ServerPlayer p) {
        ZeroNetwork.send(p, new FightMusicS2C(false));
        StatsData d = stats(p);
        if (d != null) {
            if (d.getStatus().isKnockedDown()) CombatEvent.releaseKnockdown(p, d);
            Boolean fist = b.fist.get(p.getUUID());
            if (fist != null) d.getStatus().setFriendlyFistEnabled(fist);
            sync(p);
        }
        raiseToRecoveredHealth(p);
    }

    private static void raiseToRecoveredHealth(ServerPlayer p) {
        float recovered = p.getMaxHealth() * RECOVERED_HEALTH_SHARE;
        if (p.isAlive() && p.getHealth() < recovered) p.setHealth(recovered);
    }

    private static void record(ServerPlayer p, boolean won, int kos) {
        CompoundTag persisted = p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        BattleMath.record(persisted, won, kos);
        p.getPersistentData().put(Player.PERSISTED_NBT_TAG, persisted);
    }

    public static int[] score(ServerPlayer p) {
        return BattleMath.score(p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG));
    }

    public static boolean foes(ServerPlayer a, ServerPlayer b) {
        if (BATTLES.isEmpty()) return false;
        Battle battle = battleOf(a);
        return battle != null && battle == battleOf(b) && battle.stillFighting(a.getUUID()) && battle.stillFighting(b.getUUID());
    }

    public static boolean keptApart(ServerPlayer a, ServerPlayer b) {
        return (battleOf(a) != null || battleOf(b) != null) && !foes(a, b);
    }

    public static boolean countingDown(ServerPlayer a, ServerPlayer b) {
        if (!foes(a, b)) return false;
        return !battleOf(a).fight.fighting(a.server.getTickCount());
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onAttack(LivingAttackEvent event) {
        if (BATTLES.isEmpty() || event.getEntity().level().isClientSide) return;
        ServerPlayer attacker = Rivals.attacker(event.getSource());
        if (attacker == null || !(event.getEntity() instanceof ServerPlayer victim) || attacker == victim) return;
        Battle victimBattle = battleOf(victim), attackerBattle = battleOf(attacker);
        if (victimBattle == null && attackerBattle == null) return;
        if (victimBattle != null && victimBattle == attackerBattle
                && victimBattle.stillFighting(victim.getUUID()) && victimBattle.stillFighting(attacker.getUUID())) {
            if (victimBattle.fight.fighting(victim.server.getTickCount())) return;
            event.setCanceled(true);
            attacker.displayClientMessage(Duels.waitForCountdown(), true);
            return;
        }
        event.setCanceled(true);
        attacker.displayClientMessage(keepOutLine(attackerBattle, attacker, victim).copy().withStyle(ChatFormatting.GRAY), true);
    }

    public static MutableComponent apartLine(ServerPlayer from, ServerPlayer to) {
        return keepOutLine(battleOf(from), from, to).copy();
    }

    private static Component keepOutLine(Battle attackerBattle, ServerPlayer attacker, ServerPlayer victim) {
        return attackerBattle != null && attackerBattle.fight.standing(attacker.getUUID())
                ? Component.translatableWithFallback("message.dmzzero.battle.focus", "Stick to the fighters on the stage.")
                : Component.translatableWithFallback("message.dmzzero.battle.stay_out", "%s is in a battle.", victim.getGameProfile().getName());
    }

    @SubscribeEvent
    public static void onDamage(LivingDamageEvent event) {
        if (BATTLES.isEmpty() || !(event.getEntity() instanceof ServerPlayer victim)) return;
        ServerPlayer attacker = Rivals.attacker(event.getSource());
        if (attacker == null || attacker == victim || !foes(attacker, victim)) return;
        LAST_HIT.put(victim.getUUID(), new Hit(attacker.getUUID(), victim.server.getTickCount()));
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onDeath(LivingDeathEvent event) {
        if (BATTLES.isEmpty() || event.isCanceled() || !(event.getEntity() instanceof ServerPlayer victim)) return;
        Battle b = battleOf(victim);
        if (b == null || !b.stillFighting(victim.getUUID())) return;
        if (event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        StatsData data = stats(victim);
        if (data == null) return;
        event.setCanceled(true);
        Duels.knockDown(victim, data);
        sync(victim);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p)) return;
        UUID id = p.getUUID();
        if (inLobby(p)) {
            if (id.equals(lobby.opener)) {
                callOff(p, Component.translatableWithFallback("message.dmzzero.battle.opener_left",
                        "%s logged out, so the battle is off.", p.getGameProfile().getName()));
            } else {
                lobby.leave(id);
            }
        }
        Battle b = battleOf(p);
        if (b != null) restore(b, p);
        LAST_HIT.remove(id);
    }

    static void loggedBackIn(ServerPlayer p) {
        Battle b = battleOf(p);
        if (b == null) return;
        if (b.stillFighting(p.getUUID())) b.fight.eliminate(p.getUUID(), Out.LOGGED_OUT, null);
        goHome(b, p);
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        for (Battle b : BATTLES) {
            dropPartyLifts(event.getServer(), b);
            restoreFighters(b);
        }
    }

    private static void restoreFighters(Battle b) {
        for (UUID id : b.fight.fighters()) {
            ServerPlayer p = b.players.get(id);
            if (p != null && !b.home.contains(id)) restore(b, p);
        }
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        BATTLES.clear();
        LAST_HIT.clear();
        TEST_PLAYERS.clear();
        CALLED_OFF.clear();
        lobby = null;
        preloadedSlot = NO_SLOT;
    }

    static Battle battleOf(ServerPlayer p) {
        for (Battle b : BATTLES) if (b.holds(p.getUUID())) return b;
        return null;
    }

    public static boolean involved(ServerPlayer p) {
        return battleOf(p) != null;
    }

    public static boolean sameLobby(ServerPlayer a, ServerPlayer b) {
        return inLobby(a) && inLobby(b);
    }

    public static boolean inLobby(ServerPlayer p) {
        return lobby != null && lobby.has(p.getUUID());
    }

    private static boolean lobbyOpen(long now) {
        return lobby != null && !lobby.expired(now);
    }

    private static String refuseIfIneligible(ServerPlayer p) {
        String why = ineligibleBecause(p);
        if (why != null) return refuse(p, why, reasonText(why));
        long wait = FightWait.left(p);
        return wait <= 0 ? null : refuse(p, "fought", "You were just in a fight. Try again in %s seconds.", Countdown.secondsLeft(wait));
    }

    private static String leftOutBecause(ServerPlayer p) {
        String why = ineligibleBecause(p);
        return why == null && FightWait.withPlayers(p) ? "fighting" : why;
    }

    private static String ineligibleBecause(ServerPlayer p) {
        StatsData d = stats(p);
        if (d == null || !d.getStatus().isHasCreatedCharacter()) return "no_character";
        if (!p.isAlive() || !d.getStatus().isAlive()) return "dead";
        if (d.getStatus().isKnockedDown()) return "knocked_down";
        if (Duels.sidelined(p)) return "sidelined";
        if (Duels.inDuel(p)) return "in_duel";
        if (battleOf(p) != null) return "in_battle";
        if (Tournament.Manager.runOf(p) != null) return "in_tournament";
        if (WorldBossManager.activeFor(p) != null) return "in_world_boss";
        return null;
    }

    private static String reasonText(String code) {
        return switch (code) {
            case "no_character" -> "You need a character first.";
            case "dead" -> "You can't fight while you're dead.";
            case "knocked_down" -> "Get back on your feet first.";
            case "sidelined" -> "You can't fight as a spectator, or while your fusion partner is in control.";
            case "fighting" -> "You were just in a fight with another player.";
            case "in_duel" -> "Finish your duel first.";
            case "in_battle" -> "You're already in a battle.";
            case "in_tournament" -> "Finish your tournament first.";
            case "in_world_boss" -> "Finish the World Boss fight first.";
            default -> "You can't join right now.";
        };
    }

    private static List<ServerPlayer> audience(ServerPlayer opener) {
        int range = ZeroConfig.SERVER.battleAnnounceRange.get();
        boolean wholeServer = range <= 0;
        List<ServerPlayer> out = new ArrayList<>();
        for (ServerPlayer p : opener.server.getPlayerList().getPlayers()) {
            if (wholeServer || (p.level() == opener.level() && p.distanceTo(opener) <= range)) out.add(p);
        }
        return out;
    }

    private static List<ServerPlayer> online(MinecraftServer server, Battle b, List<UUID> ids) {
        List<ServerPlayer> out = new ArrayList<>();
        for (UUID id : ids) {
            if (b.home.contains(id)) continue;
            ServerPlayer p = find(server, id);
            if (p != null) out.add(p);
        }
        return out;
    }

    static ServerPlayer find(MinecraftServer server, UUID id) {
        ServerPlayer p = server.getPlayerList().getPlayer(id);
        if (p != null) return p;
        ServerPlayer fake = TEST_PLAYERS.get(id);
        return fake != null && !fake.isRemoved() ? fake : null;
    }

    private static boolean knockedDown(ServerPlayer p) {
        StatsData d = stats(p);
        return d != null && d.getStatus().isKnockedDown();
    }

    private static String refuseAlreadyIn(ServerPlayer p) {
        return refuse(p, "already_in", "You're already in the open battle.");
    }

    private static String refuseNoBattle(ServerPlayer p) {
        return refuse(p, "no_battle", "There's no open battle to join.");
    }

    private static String refuse(ServerPlayer who, String code, String text, Object... args) {
        who.sendSystemMessage(Component.translatableWithFallback("message.dmzzero.battle." + code, text, args).withStyle(ChatFormatting.RED));
        return code;
    }

    private static StatsData stats(ServerPlayer p) {
        return StatsProvider.get(StatsCapability.INSTANCE, p).orElse(null);
    }

    private static void sync(ServerPlayer p) {
        if (p.connection != null && !(p instanceof FakePlayer)) NetworkHandler.sendToTrackingEntityAndSelf(new StatsSyncS2C(p), p);
    }

    public static void addTestPlayer(ServerPlayer p) {
        TEST_PLAYERS.put(p.getUUID(), p);
    }

    public static void clearTest() {
        TEST_PLAYERS.clear();
        CALLED_OFF.clear();
    }

    public static boolean beginAt(MinecraftServer server, long now) {
        return begin(server, now) != null;
    }

    public static int slotOf(ServerPlayer p) {
        Battle b = battleOf(p);
        return b == null ? -1 : b.slot;
    }

    public static int kosOf(ServerPlayer p) {
        Battle b = battleOf(p);
        return b == null ? 0 : b.fight.kos(p.getUUID());
    }

    public static Out outReason(ServerPlayer p) {
        Battle b = battleOf(p);
        return b == null ? null : b.fight.reason(p.getUUID());
    }

    public static void stopAll(MinecraftServer server) {
        long now = server.getTickCount();
        for (Battle b : BATTLES) {
            if (!b.ended()) b.endedAt = now;
            finish(server, b);
        }
        BATTLES.clear();
        lobby = null;
        releaseStage(server);
    }

    public static int active() {
        return BATTLES.size();
    }

    public static Result lastResult() {
        return lastResult;
    }

    public static String lastElimination() {
        return lastElimination;
    }
}
