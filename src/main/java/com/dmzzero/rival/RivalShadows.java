package com.dmzzero.rival;

import com.dmzzero.DMZZero;
import com.dmzzero.Titles;
import com.dmzzero.ZeroConfig;
import com.dmzzero.kishare.StreamMath;
import com.dmzzero.status.TickCost;
import com.dragonminez.common.init.MainEntities;
import com.dragonminez.common.init.entities.IBattlePower;
import com.dragonminez.common.init.entities.ShadowDummyEntity;
import com.dragonminez.common.network.C2S.SummonPlayerShadowDummyC2S;
import com.dragonminez.common.stats.StatsCapability;
import com.dragonminez.common.stats.StatsProvider;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID)
public final class RivalShadows {
    private static final int COST = TickCost.id("growth.rivals", () -> RivalShadows.ACTIVE.size() + RivalShadows.COOLDOWN.size());
    public static final String TAG = "dmzzero_rival_shadow";
    private static final String DMZ_QUEST_OWNER = "dmz_quest_owner";
    private static final String DMZ_SHADOW_PERCENT = "dmz_shadow_percent";
    private static final String DMZ_STATS_CONFIGURED = "dmz_stats_configured";
    private static final int DMZ_HIGHEST_SHADOW_PERCENT = 75;
    private static final double DMZ_SHADOW_DAMAGE_SHARE = 0.75;
    private static final long TICKS_PER_MINUTE = 1200L;
    private static final int TICK_EVERY = 10;
    private static final double LEASH = 48;
    private static final double SPAWN_DISTANCE = 3;
    private static final Map<UUID, Active> ACTIVE = new HashMap<>();
    private static final Map<UUID, Long> COOLDOWN = new HashMap<>();
    private static int faded;
    private static Integer testWait;

    private record Active(UUID shadow, ServerLevel level, long until, String rivalName, ServerPlayer owner) {
    }

    private RivalShadows() {
    }

    public static String summon(ServerPlayer player) {
        if (!ZeroConfig.SERVER.rivals.get() || !ZeroConfig.SERVER.rivalShadows.get()) return say(player, "disabled", "Rival shadows are turned off on this server.");
        CompoundTag persisted = RivalData.persisted(player);
        if (RivalData.rival(persisted) == null) return say(player, "no_rival", "You have no rival to face.");
        String rivalName = RivalData.name(persisted);
        RivalData.Snapshot snap = RivalData.snapshot(persisted);
        if (snap == null) return say(player, "no_snapshot", "Fight %s once first, so you know what you're up against.", rivalName);
        if (ACTIVE.containsKey(player.getUUID())) return say(player, "active", "Your rival's shadow is already out.");
        long now = player.server.getTickCount();
        Long ready = COOLDOWN.get(player.getUUID());
        if (ready != null && now < ready) return say(player, "cooldown", "You can call up a shadow again in %s min.", minutesLeft(ready - now));

        ServerLevel level = player.serverLevel();
        ShadowDummyEntity dummy = MainEntities.SHADOW_DUMMY.get().create(level);
        if (dummy == null) return sayFailed(player);
        Vec3 at = player.position().add(Vec3.directionFromRotation(0, player.getYRot()).scale(SPAWN_DISTANCE));
        dress(dummy, player, at, snap, RivalData.rival(persisted), rivalName);
        if (!level.addFreshEntity(dummy)) return sayFailed(player);
        dummy.setTarget(player);
        ACTIVE.put(player.getUUID(), new Active(dummy.getUUID(), level, now + ZeroConfig.SERVER.shadowMinutes.get() * TICKS_PER_MINUTE, rivalName, player));
        startCooldown(player, now);
        showArrival(level, at, player.getY(), snap.aura());
        player.sendSystemMessage(Component.translatableWithFallback("message.dmzzero.shadow.summoned", "The shadow of %s steps out.",
                Component.literal(rivalName).withStyle(ChatFormatting.BOLD)).withStyle(ChatFormatting.DARK_PURPLE));
        DMZZero.LOG.info("{} called up the shadow of their rival {}", player.getGameProfile().getName(), rivalName);
        return "ok";
    }

    private static long minutesLeft(long ticks) {
        return (ticks + TICKS_PER_MINUTE - 1) / TICKS_PER_MINUTE;
    }

    private static String sayFailed(ServerPlayer player) {
        return say(player, "failed", "The shadow wouldn't take shape.");
    }

    private static void dress(ShadowDummyEntity dummy, ServerPlayer player, Vec3 at, RivalData.Snapshot snap, UUID rival, String rivalName) {
        dummy.moveTo(at.x, player.getY(), at.z, player.getYRot() + 180f, 0f);
        setStatsUnclamped(dummy, snap.scaled(ZeroConfig.SERVER.shadowStrength.get()));
        dummy.setOwner(player);
        CompoundTag tag = dummy.getPersistentData();
        tag.putString(DMZ_QUEST_OWNER, player.getStringUUID());
        tag.putBoolean(SummonPlayerShadowDummyC2S.TAG_PLAYER_SHADOW, true);
        tag.putInt(DMZ_SHADOW_PERCENT, DMZ_HIGHEST_SHADOW_PERCENT);
        tag.putString(TAG, rival.toString());
        dummy.setCustomName(Component.translatableWithFallback("entity.dmzzero.rival_shadow", "Shadow of %s", rivalName));
        dummy.setCustomNameVisible(true);
    }

    private static void startCooldown(ServerPlayer player, long now) {
        COOLDOWN.values().removeIf(end -> end <= now);
        COOLDOWN.put(player.getUUID(), now + waitMinutes() * TICKS_PER_MINUTE);
    }

    private static long waitMinutes() {
        return testWait != null ? testWait : ZeroConfig.SERVER.shadowCooldown.get();
    }

    public static void setTestWait(Integer minutes) {
        testWait = minutes;
    }

    private static void showArrival(ServerLevel level, Vec3 at, double feetY, int aura) {
        float[] rgb = StreamMath.rgb(aura);
        level.sendParticles(new DustParticleOptions(new Vector3f(rgb[0], rgb[1], rgb[2]), 2f), at.x, feetY + 1, at.z, 40, 0.4, 0.9, 0.4, 0.02);
        level.sendParticles(ParticleTypes.LARGE_SMOKE, at.x, feetY + 0.5, at.z, 20, 0.4, 0.5, 0.4, 0.02);
        level.playSound(null, at.x, feetY, at.z, SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 0.35f, 1.6f);
    }

    static void setStatsUnclamped(ShadowDummyEntity dummy, RivalData.Snapshot s) {
        var hp = dummy.getAttribute(Attributes.MAX_HEALTH);
        if (hp != null) hp.setBaseValue(Math.max(1.0, s.maxHealth()));
        dummy.setHealth((float) (s.maxHealth() + s.defense()));
        if (dummy instanceof IBattlePower bp) bp.setBattlePower((int) Math.min(Integer.MAX_VALUE, s.battlePower()));
        var attack = dummy.getAttribute(Attributes.ATTACK_DAMAGE);
        if (attack != null) attack.setBaseValue(s.melee() * DMZ_SHADOW_DAMAGE_SHARE);
        dummy.setKiBlastDamage((float) (s.ki() * DMZ_SHADOW_DAMAGE_SHARE));
        dummy.getPersistentData().putBoolean(DMZ_STATS_CONFIGURED, true);
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        long start = TickCost.start();
        serverTick(event);
        TickCost.add(COST, start);
    }

    private static void serverTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || ACTIVE.isEmpty() || event.getServer().getTickCount() % TICK_EVERY != 0) return;
        tick(event.getServer().getTickCount());
    }

    public static void tick(long now) {
        for (Iterator<Map.Entry<UUID, Active>> it = ACTIVE.entrySet().iterator(); it.hasNext(); ) {
            if (over(it.next().getValue(), now)) it.remove();
        }
    }

    private static boolean over(Active a, long now) {
        Entity shadow = a.level.getEntity(a.shadow);
        ServerPlayer owner = a.owner.isRemoved() ? null : a.owner;
        if (shadow == null || !shadow.isAlive()) {
            boolean ownerKnockedDown = owner != null && knockedDown(owner);
            if (ownerKnockedDown) {
                owner.sendSystemMessage(Component.translatableWithFallback("message.dmzzero.shadow.won",
                        "The shadow of %s wins this one.", a.rivalName).withStyle(ChatFormatting.DARK_PURPLE));
            }
            return true;
        }
        boolean leash = owner == null || owner.level() != a.level || owner.distanceToSqr(shadow) > LEASH * LEASH;
        if (now < a.until && !leash) return false;
        fade(shadow);
        if (owner != null) owner.sendSystemMessage(Component.translatableWithFallback("message.dmzzero.shadow.faded",
                "The shadow of %s fades.", a.rivalName).withStyle(ChatFormatting.GRAY));
        return true;
    }

    private static boolean knockedDown(ServerPlayer p) {
        return StatsProvider.get(StatsCapability.INSTANCE, p).map(d -> d.getStatus().isKnockedDown()).orElse(false);
    }

    private static void fade(Entity shadow) {
        if (shadow.level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.LARGE_SMOKE, shadow.getX(), shadow.getY() + 1, shadow.getZ(), 24, 0.3, 0.8, 0.3, 0.02);
        }
        faded++;
        if (shadow instanceof ShadowDummyEntity dummy) SummonPlayerShadowDummyC2S.dismissByDummy(dummy);
        else shadow.discard();
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onDeath(LivingDeathEvent event) {
        if (event.isCanceled() || !(event.getEntity() instanceof ShadowDummyEntity dummy) || !dummy.getPersistentData().contains(TAG)) return;
        ServerPlayer killer = Rivals.attacker(event.getSource());
        UUID owner = ownerOf(dummy.getUUID());
        if (owner == null) return;
        Active a = ACTIVE.remove(owner);
        if (killer == null || !killer.getUUID().equals(owner)) return;
        Titles.show(killer, Component.translatableWithFallback("title.dmzzero.shadow.defeated", "Shadow Defeated").withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.BOLD),
                Component.literal(a.rivalName), 10, 50, 20);
        killer.serverLevel().playSound(null, killer.getX(), killer.getY(), killer.getZ(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.7f, 0.8f);
    }

    private static UUID ownerOf(UUID shadow) {
        UUID owner = null;
        for (Map.Entry<UUID, Active> e : ACTIVE.entrySet()) if (e.getValue().shadow.equals(shadow)) owner = e.getKey();
        return owner;
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        Active a = ACTIVE.remove(event.getEntity().getUUID());
        if (a != null) fadeShadow(a);
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        fadeShadows();
    }

    private static void fadeShadows() {
        ACTIVE.values().forEach(RivalShadows::fadeShadow);
        ACTIVE.clear();
    }

    private static void fadeShadow(Active a) {
        Entity shadow = a.level.getEntity(a.shadow);
        if (shadow != null) fade(shadow);
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        ACTIVE.clear();
        COOLDOWN.clear();
    }

    private static String say(ServerPlayer player, String code, String text, Object... args) {
        player.sendSystemMessage(Component.translatableWithFallback("message.dmzzero.shadow." + code, text, args).withStyle(ChatFormatting.GRAY));
        return code;
    }

    public static ShadowDummyEntity shadowOf(ServerPlayer player) {
        Active a = ACTIVE.get(player.getUUID());
        return a != null && a.level.getEntity(a.shadow) instanceof ShadowDummyEntity d ? d : null;
    }

    public static void dismiss(ServerPlayer player) {
        Active a = ACTIVE.remove(player.getUUID());
        if (a != null) fadeShadow(a);
        COOLDOWN.remove(player.getUUID());
    }

    public static void expire(ServerPlayer player) {
        Active a = ACTIVE.get(player.getUUID());
        if (a != null) ACTIVE.put(player.getUUID(), new Active(a.shadow, a.level, 0, a.rivalName, a.owner));
    }

    public static boolean active(ServerPlayer player) {
        return ACTIVE.containsKey(player.getUUID());
    }

    public static int faded() {
        return faded;
    }
}
