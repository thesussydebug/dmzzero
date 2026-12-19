package com.dmzzero.beam;

import com.dmzzero.DMZZero;
import com.dmzzero.News;
import com.dmzzero.ZeroConfig;
import com.dmzzero.beam.BeamMath.Contact;
import com.dmzzero.beam.BeamMath.V;
import com.dmzzero.status.TickCost;
import com.dragonminez.common.combat.logic.player.TargetHelper;
import com.dragonminez.common.init.MainSounds;
import com.dragonminez.common.init.entities.ki.KiWaveEntity;
import com.dragonminez.common.stats.StatsCapability;
import com.dragonminez.common.stats.StatsProvider;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID)
public final class CombinedBeams {
    private static final int COST = TickCost.id("beams.combined", () -> CombinedBeams.FIRED.size() + CombinedBeams.GROUPS.size() + CombinedBeams.CAPS.size());
    public static final double AHEAD = 3.0;
    private static final double EDGE_BLEND = 0.5;
    private static final double MIN_LEADER_SIZE = 0.1;
    private static final long NEVER_SEEN_FIRING = Long.MAX_VALUE / 4;
    private static final int JOINING_BEAM = 1;
    private static final int FLASH_RAYS = 24;

    private record Fired(ServerLevel level, long firstSeenAt) {
    }

    private static final Map<UUID, Fired> FIRED = new HashMap<>();
    private static final List<Group> GROUPS = new ArrayList<>();
    private static final Map<KiWaveEntity, Double> CAPS = new IdentityHashMap<>();
    private static final Set<UUID> SPENT = new HashSet<>();
    private static final Map<ResourceKey<Level>, List<KiWaveEntity>> WAVES = new HashMap<>();
    private static String lastNews = "";

    public static final class Group {
        final ServerLevel level;
        KiWaveEntity leader;
        final List<KiWaveEntity> helpers = new ArrayList<>();
        double damageBonus;
        double sizeBonus;
        int ownBorder;
        boolean handedOver;

        Group(ServerLevel level, KiWaveEntity leader) {
            this.level = level;
            this.leader = leader;
            this.ownBorder = leader.getColorBorder();
        }

        public KiWaveEntity leader() {
            return leader;
        }

        public List<KiWaveEntity> helpers() {
            return helpers;
        }

        public boolean handedOver() {
            return handedOver;
        }

        int size() {
            return helpers.size() + 1;
        }

        long firstFired() {
            long first = fireTime(leader);
            for (KiWaveEntity h : helpers) first = Math.min(first, fireTime(h));
            return first;
        }

        boolean contains(KiWaveEntity beam) {
            return leader == beam || helpers.contains(beam);
        }
    }

    private CombinedBeams() {
    }

    public static boolean enabled() {
        return ZeroConfig.read(ZeroConfig.SERVER.combinedBeams, true);
    }

    private static int window() {
        return ZeroConfig.read(ZeroConfig.SERVER.beamFireWindow, 20);
    }

    private static int maxAngle() {
        return ZeroConfig.read(ZeroConfig.SERVER.beamMaxAngle, 75);
    }

    private static int maxBeams() {
        return ZeroConfig.read(ZeroConfig.SERVER.beamMaxCombined, 4);
    }

    private static double damageShare() {
        return ZeroConfig.read(ZeroConfig.SERVER.beamDamageShare, 1.0);
    }

    private static double sizeShare() {
        return ZeroConfig.read(ZeroConfig.SERVER.beamSizeShare, 0.5);
    }

    private static boolean overhaul() {
        return ModList.get().isLoaded("dmzrevamp");
    }

    public static float capLength(KiWaveEntity beam, float length) {
        boolean clientSide = beam.level().isClientSide();
        if (clientSide) return length;
        Double cap = CAPS.get(beam);
        return cap == null ? length : Math.min(length, cap.floatValue());
    }

    public static Group groupOf(KiWaveEntity beam) {
        for (Group g : GROUPS) if (g.contains(beam)) return g;
        return null;
    }

    public static Double capOf(KiWaveEntity beam) {
        return CAPS.get(beam);
    }

    static long fireTime(KiWaveEntity beam) {
        Fired f = FIRED.get(beam.getUUID());
        return f == null ? NEVER_SEEN_FIRING : f.firstSeenAt();
    }

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        long start = TickCost.start();
        levelTick(event);
        TickCost.add(COST, start);
    }

    private static void levelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.level instanceof ServerLevel level)) return;
        if (!enabled()) {
            if (!GROUPS.isEmpty()) dissolveAll(level);
            return;
        }
        List<KiWaveEntity> known = WAVES.get(level.dimension());
        if (known != null) known.removeIf(w -> w.isRemoved() || w.level() != level);
        if ((known == null || known.isEmpty()) && GROUPS.isEmpty() && FIRED.isEmpty()) return;
        List<KiWaveEntity> firing = new ArrayList<>();
        if (known != null) for (KiWaveEntity w : known) if (w.isFiring() && w.getOwner() instanceof Player) firing.add(w);
        tick(level, firing, level.getGameTime());
    }

    public static void tick(ServerLevel level, List<KiWaveEntity> firing, long now) {
        for (KiWaveEntity w : firing) FIRED.putIfAbsent(w.getUUID(), new Fired(level, now));
        if (!firing.isEmpty() || inLevel(level)) {
            keepUp(level);
            findNew(level, firing);
        }
        forgetGoneBeams(level);
    }

    private static void forgetGoneBeams(ServerLevel level) {
        FIRED.entrySet().removeIf(e -> e.getValue().level() == level && level.getEntity(e.getKey()) == null);
        SPENT.removeIf(id -> !FIRED.containsKey(id));
    }

    public static boolean tracking(ServerLevel level, KiWaveEntity beam) {
        List<KiWaveEntity> known = WAVES.get(level.dimension());
        return known != null && known.contains(beam);
    }

    public static List<KiWaveEntity> waves(ServerLevel level) {
        return Collections.unmodifiableList(WAVES.getOrDefault(level.dimension(), List.of()));
    }

    private static boolean inLevel(ServerLevel level) {
        for (Group g : GROUPS) if (g.level == level) return true;
        return false;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onJoin(EntityJoinLevelEvent event) {
        if (event.getEntity() instanceof KiWaveEntity w && event.getLevel() instanceof ServerLevel level) {
            WAVES.computeIfAbsent(level.dimension(), k -> new ArrayList<>()).add(w);
        }
    }

    @SubscribeEvent
    public static void onLevelUnload(LevelEvent.Unload event) {
        if (event.getLevel() instanceof ServerLevel level) WAVES.remove(level.dimension());
    }

    private static boolean live(KiWaveEntity beam) {
        if (beam.isRemoved() || !beam.isFiring() || !(beam.getOwner() instanceof Player owner) || !owner.isAlive()) return false;
        return !StatsProvider.get(StatsCapability.INSTANCE, owner).map(d -> d.getStatus().isKnockedDown()).orElse(false);
    }

    private static boolean allies(KiWaveEntity a, KiWaveEntity b) {
        return a.getOwner() instanceof Player pa && b.getOwner() instanceof Player pb && pa != pb
                && TargetHelper.areFriendlyPlayers(pa, pb) && TargetHelper.areFriendlyPlayers(pb, pa);
    }

    private static void keepUp(ServerLevel level) {
        for (Iterator<Group> it = GROUPS.iterator(); it.hasNext(); ) {
            Group g = it.next();
            if (g.level == level && !stillCombined(g)) it.remove();
        }
    }

    private static boolean stillCombined(Group g) {
        if (!live(g.leader)) {
            release(g);
            return false;
        }
        dropStoppedHelpers(g);
        if (g.handedOver) {
            if (g.leader.isClashLocked()) return true;
            markClashed(g);
            release(g);
            return false;
        }
        if (g.leader.isClashLocked() && overhaul()) {
            g.handedOver = true;
            removeBonus(g);
            return true;
        }
        if (g.helpers.isEmpty()) {
            release(g);
            return false;
        }
        applyBonus(g);
        return true;
    }

    private static void dropStoppedHelpers(Group g) {
        boolean dropped = g.helpers.removeIf(h -> {
            boolean gone = !live(h) || !allies(g.leader, h);
            if (gone) CAPS.remove(h);
            return gone;
        });
        if (dropped && !g.helpers.isEmpty()) blendEdgeColour(g);
    }

    private static void markClashed(Group g) {
        SPENT.add(g.leader.getUUID());
        for (KiWaveEntity h : g.helpers) SPENT.add(h.getUUID());
    }

    private static void findNew(ServerLevel level, List<KiWaveEntity> firing) {
        double maxAngle = maxAngle();
        int window = window();
        for (int i = 0; i < firing.size(); i++) {
            for (int j = i + 1; j < firing.size(); j++) tryToCombine(level, firing.get(i), firing.get(j), maxAngle, window);
        }
    }

    private static void tryToCombine(ServerLevel level, KiWaveEntity a, KiWaveEntity b, double maxAngle, int window) {
        if (a.isClashLocked() || b.isClashLocked() || SPENT.contains(a.getUUID()) || SPENT.contains(b.getUUID())) return;
        if (!live(a) || !live(b) || !allies(a, b)) return;
        Group ga = groupOf(a), gb = groupOf(b);
        if (ga != null && gb != null) return;
        if (heldAtMeet(ga, a) || heldAtMeet(gb, b)) return;
        Group group = ga != null ? ga : gb;
        KiWaveEntity joining = ga != null ? b : a;
        KiWaveEntity other = ga != null ? a : b;
        if (group != null && (group.handedOver || group.size() >= maxBeams())) return;
        long otherFired = group != null ? group.firstFired() : fireTime(other);
        if (!BeamMath.firedTogether(fireTime(joining), otherFired, window)) return;
        if (BeamMath.angleDeg(dir(joining), dir(other)) > maxAngle) return;
        Contact c = contact(joining, other);
        if (c == null) return;
        join(level, group, other, joining, c);
    }

    private static boolean heldAtMeet(Group group, KiWaveEntity beam) {
        return group != null && group.leader != beam;
    }

    static V dir(KiWaveEntity beam) {
        return BeamMath.direction(beam.getClashPitch(), beam.getClashYaw());
    }

    static V origin(KiWaveEntity beam) {
        return new V(beam.getX(), beam.getY(), beam.getZ());
    }

    static Contact contact(KiWaveEntity a, KiWaveEntity b) {
        return BeamMath.contact(origin(a), dir(a), a.getClashBeamLength(), a.getSize(),
                origin(b), dir(b), b.getClashBeamLength(), b.getSize(), AHEAD);
    }

    private static void join(ServerLevel level, Group group, KiWaveEntity other, KiWaveEntity joining, Contact joiningMeetsOther) {
        boolean joiningLeads = BeamMath.leader(new double[]{other.getKiDamage(), joining.getKiDamage()},
                new long[]{fireTime(other), fireTime(joining)}) == JOINING_BEAM;
        if (group == null) group = newGroup(level, other, joining, joiningLeads, joiningMeetsOther);
        else if (joiningLeads) newcomerTakesTheLead(group, joining, joiningMeetsOther);
        else addHelper(group, joining, joiningMeetsOther.alongA());
        applyBonus(group);
        blendEdgeColour(group);
        announce(level, group, joiningMeetsOther.point());
    }

    private static Group newGroup(ServerLevel level, KiWaveEntity other, KiWaveEntity joining, boolean joiningLeads, Contact joiningMeetsOther) {
        KiWaveEntity leader = joiningLeads ? joining : other;
        KiWaveEntity helper = joiningLeads ? other : joining;
        Group group = new Group(level, leader);
        GROUPS.add(group);
        addHelper(group, helper, joiningLeads ? joiningMeetsOther.alongB() : joiningMeetsOther.alongA());
        return group;
    }

    private static void newcomerTakesTheLead(Group group, KiWaveEntity joining, Contact joiningMeetsOther) {
        removeBonus(group);
        KiWaveEntity oldLeader = group.leader;
        restoreBorder(oldLeader, group.ownBorder);
        group.leader = joining;
        group.ownBorder = joining.getColorBorder();
        addHelper(group, oldLeader, joiningMeetsOther.alongB());
    }

    private static void addHelper(Group g, KiWaveEntity helper, double cap) {
        g.helpers.add(helper);
        CAPS.put(helper, cap);
        helper.setBeamLength((float) Math.min(helper.getBeamLength(), cap));
    }

    private static void applyBonus(Group g) {
        double[] damages = new double[g.helpers.size()];
        double[] sizes = new double[g.helpers.size()];
        for (int i = 0; i < damages.length; i++) {
            damages[i] = g.helpers.get(i).getKiDamage();
            sizes[i] = g.helpers.get(i).getSize();
        }
        swapBonus(g, BeamMath.bonus(damages, damageShare()), BeamMath.bonus(sizes, sizeShare()));
    }

    private static void removeBonus(Group g) {
        swapBonus(g, 0, 0);
    }

    private static void swapBonus(Group g, double damageBonus, double sizeBonus) {
        KiWaveEntity leader = g.leader;
        if (damageBonus != g.damageBonus) {
            leader.setKiDamage((float) Math.max(0, BeamMath.reapply(leader.getKiDamage(), g.damageBonus, damageBonus)));
            g.damageBonus = damageBonus;
        }
        if (sizeBonus != g.sizeBonus) {
            leader.setSize((float) Math.max(MIN_LEADER_SIZE, BeamMath.reapply(leader.getSize(), g.sizeBonus, sizeBonus)));
            g.sizeBonus = sizeBonus;
        }
    }

    private static void blendEdgeColour(Group g) {
        int[] mains = new int[g.helpers.size()];
        for (int i = 0; i < mains.length; i++) mains[i] = g.helpers.get(i).getColor();
        int edge = BeamMath.blend(g.ownBorder, BeamMath.average(mains), EDGE_BLEND);
        g.leader.setColors(g.leader.getColor(), edge, g.leader.getColorOutline());
    }

    private static void restoreBorder(KiWaveEntity beam, int border) {
        beam.setColors(beam.getColor(), border, beam.getColorOutline());
    }

    private static void release(Group g) {
        for (KiWaveEntity h : g.helpers) CAPS.remove(h);
        if (!g.leader.isRemoved()) {
            if (!g.handedOver) removeBonus(g);
            restoreBorder(g.leader, g.ownBorder);
        }
        g.helpers.clear();
    }

    private static void dissolveAll(ServerLevel level) {
        GROUPS.removeIf(g -> {
            if (g.level != level) return false;
            release(g);
            return true;
        });
    }

    private static void announce(ServerLevel level, Group g, V at) {
        flashAt(level, at);
        Component line = Component.translatableWithFallback("message.dmzzero.beams.combined", "%s combine their beams!", listNames(ownerNames(g)));
        lastNews = line.getString();
        for (ServerPlayer p : level.players()) {
            if (firedBy(g, p) || News.hears(p, at.x(), at.y(), at.z())) p.displayClientMessage(line, true);
        }
    }

    private static boolean firedBy(Group g, ServerPlayer p) {
        if (g.leader.getOwner() == p) return true;
        for (KiWaveEntity h : g.helpers) if (h.getOwner() == p) return true;
        return false;
    }

    private static void flashAt(ServerLevel level, V at) {
        level.sendParticles(ParticleTypes.FLASH, at.x(), at.y(), at.z(), 1, 0, 0, 0, 0);
        level.sendParticles(ParticleTypes.EXPLOSION, at.x(), at.y(), at.z(), 2, 0.4, 0.4, 0.4, 0);
        for (int i = 0; i < FLASH_RAYS; i++) {
            double a = i * (Math.PI * 2 / FLASH_RAYS);
            level.sendParticles(ParticleTypes.END_ROD, at.x(), at.y(), at.z(), 0, Math.cos(a), 0, Math.sin(a), 0.35);
        }
        level.playSound(null, at.x(), at.y(), at.z(), MainSounds.KI_KAME_FIRE.get(), SoundSource.PLAYERS, 1.2F, 0.8F);
        level.playSound(null, at.x(), at.y(), at.z(), MainSounds.KI_EXPLOSION_IMPACT.get(), SoundSource.PLAYERS, 0.8F, 1.2F);
    }

    private static List<String> ownerNames(Group g) {
        List<String> names = new ArrayList<>();
        names.add(nameOf(g.leader));
        for (KiWaveEntity h : g.helpers) names.add(nameOf(h));
        return names;
    }

    public static String lastNews() {
        return lastNews;
    }

    private static String nameOf(KiWaveEntity beam) {
        return beam.getOwner() == null ? "?" : beam.getOwner().getName().getString();
    }

    public static String listNames(List<String> names) {
        if (names.size() <= 1) return names.isEmpty() ? "" : names.get(0);
        return String.join(", ", names.subList(0, names.size() - 1)) + " and " + names.get(names.size() - 1);
    }

    public static void setFireTime(KiWaveEntity beam, long time) {
        if (beam.level() instanceof ServerLevel level) FIRED.put(beam.getUUID(), new Fired(level, time));
    }

    public static void clearAll() {
        for (Group g : GROUPS) release(g);
        GROUPS.clear();
        CAPS.clear();
        FIRED.clear();
        SPENT.clear();
    }

    @SubscribeEvent
    public static void onStopping(ServerStoppingEvent event) {
        GROUPS.clear();
        CAPS.clear();
        FIRED.clear();
        SPENT.clear();
        WAVES.clear();
    }
}
