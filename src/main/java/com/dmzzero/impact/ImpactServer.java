package com.dmzzero.impact;

import com.dmzzero.DMZZero;
import com.dmzzero.ZeroConfig;
import com.dmzzero.form.TransformBurst;
import com.dmzzero.sense.PowerSense;
import com.dmzzero.status.TickCost;
import com.dragonminez.common.config.FormConfig;
import com.dragonminez.common.events.DMZEvent;
import com.dragonminez.common.stats.StatsCapability;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.stats.StatsProvider;
import com.dragonminez.common.stats.character.Character;
import com.dragonminez.common.stats.character.Status;
import com.dragonminez.common.stats.extras.ActionMode;
import com.dragonminez.common.util.TransformationsHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static com.dmzzero.impact.ImpactProfile.*;

@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID)
public final class ImpactServer {
    private static final int COST = TickCost.id("fighting.impacts", () -> ImpactServer.STATES.size());
    static final int LINGER_TICKS = 100;
    static final int FIRST_TIME_ECHO_TICKS = 10;
    private static final int CRACK_GROWS_EVERY_TICKS = 4;
    private static final int CRACK_ERASED = -1;
    private static final int CRACK_PLACING_TRIES_EACH = 3;
    private static final int LIGHTNING_COOLDOWN_TICKS = 12;
    private static final float LIGHT_PULSES_FROM = 0.75f;
    private static final float DARK_PULSES_FROM = 0.5f;
    private static final int DARK_PULSE_EVERY_TICKS = 8;
    private static final float TRANSFORM_SCATTERS_FROM = 0.35f;
    private static final float TRANSFORM_STIR_MIN = 0.2f;
    private static final float CHARGE_CRACKS_FROM = 0.4f;
    private static final float CHARGE_CRACKS_SPAN = 0.6f;
    private static final float CHARGE_SCATTERS_FROM = 0.5f;
    private static final float CHARGE_STIR_MIN = 0.3f;
    private static final Map<UUID, State> STATES = new HashMap<>();

    private ImpactServer() {
    }

    record Target(FormConfig.FormData form, String group, boolean stack, ImpactProfile profile) {
        String key() {
            return (stack ? "s|" : "f|") + group + "|" + form.getName();
        }
    }

    static final class Crack {
        final BlockPos pos;
        final int slot;
        final int id;
        final long born;
        int stage;

        Crack(BlockPos pos, int slot, int id, long born) {
            this.pos = pos;
            this.slot = slot;
            this.id = id;
            this.born = born;
        }

        void show(ServerLevel level) {
            level.destroyBlockProgress(id, pos, 0);
        }

        void setStage(ServerLevel level, int next) {
            stage = Math.min(ImpactMath.FULL_CRACK_STAGE, next);
            level.destroyBlockProgress(id, pos, stage);
        }

        void growToward(ServerLevel level, int cap, long now) {
            if (stage < cap && (now - born) % CRACK_GROWS_EVERY_TICKS == 0) setStage(level, stage + 1);
        }

        void erase(ServerLevel level) {
            level.destroyBlockProgress(id, pos, CRACK_ERASED);
        }

        static boolean anyAt(List<Crack> cracks, BlockPos pos) {
            for (Crack c : cracks) if (c.pos.equals(pos)) return true;
            return false;
        }
    }

    static final class State {
        final List<Crack> cracks = new ArrayList<>();
        ServerLevel crackLevel;
        long crackExpire = -1;
        int auraTicks;
        int lightningCooldown;
        long nextPulse;
        float progress;
        String chargeKey;
        long echoAt = -1;
        ImpactProfile echo;
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        long start = TickCost.start();
        playerTick(event);
        TickCost.add(COST, start);
    }

    private static void playerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) return;
        tick(player);
    }

    @SubscribeEvent
    public static void onFormChange(DMZEvent.FormChangeEvent event) {
        reached(event.getPlayer(), event.getOldGroup(), event.getOldForm(), event.getNewGroup(), event.getNewForm(), false);
    }

    @SubscribeEvent
    public static void onStackFormChange(DMZEvent.StackFormChangeEvent event) {
        reached(event.getPlayer(), event.getOldGroup(), event.getOldForm(), event.getNewGroup(), event.getNewForm(), true);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        State s = STATES.remove(event.getEntity().getUUID());
        if (s != null) clearCracks(s);
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        STATES.clear();
        ImpactLookup.clearCache();
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        ImpactCommand.register(event.getDispatcher());
    }

    static State state(ServerPlayer player) {
        return STATES.computeIfAbsent(player.getUUID(), id -> new State());
    }

    static void tick(ServerPlayer player) {
        StatsData data = player.isAlive() && !player.isSpectator()
                ? StatsProvider.get(StatsCapability.INSTANCE, player).orElse(null) : null;
        long now = player.server.getTickCount();
        if (data == null || !data.getStatus().isHasCreatedCharacter()) {
            State s = STATES.get(player.getUUID());
            if (s != null) settle(s, now);
            return;
        }
        State s = state(player);
        ServerLevel level = player.serverLevel();
        firstTimeEcho(level, player, s, now);
        Target target = ZeroConfig.SERVER.transformations.get() ? target(data) : null;
        if (target != null) {
            s.auraTicks = 0;
            transforming(level, player, s, target, data.getResources().getActionCharge() / 100f, now);
        } else if (ZeroConfig.SERVER.auras.get() && charging(data.getStatus())) {
            s.chargeKey = null;
            charging(level, player, data, s, now);
        } else {
            s.chargeKey = null;
            s.auraTicks = 0;
            settle(s, now);
        }
    }

    private static void firstTimeEcho(ServerLevel level, ServerPlayer player, State s, long now) {
        if (s.echoAt < 0 || now < s.echoAt) return;
        if (s.echo != null) ImpactWorld.shockwaveHeardFar(level, player, s.echo);
        s.echoAt = -1;
        s.echo = null;
    }

    static boolean charging(Status status) {
        return status.isChargingKi() && !status.isDescending() && !status.isActionCharging();
    }

    static Target target(StatsData data) {
        Status status = data.getStatus();
        if (!status.isActionCharging()) return null;
        Character c = data.getCharacter();
        ActionMode mode = status.getSelectedAction();
        FormConfig.FormData next;
        String group;
        boolean stack;
        if (mode == ActionMode.FORM) {
            next = TransformationsHelper.getNextAvailableForm(data);
            group = TransformationsHelper.getTransformTargetGroup(data);
            stack = false;
        } else if (mode == ActionMode.STACK) {
            next = TransformationsHelper.getNextAvailableStackForm(data);
            group = c.hasActiveStackForm() ? c.getActiveStackFormGroup() : c.getSelectedStackFormGroup();
            stack = true;
        } else {
            return null;
        }
        if (next == null || group == null) return null;
        ImpactProfile profile = ImpactLookup.forPlayer(data, group, next, stack);
        return profile == null ? null : new Target(next, group, stack, profile);
    }

    static void transforming(ServerLevel level, ServerPlayer player, State s, Target t, float rawCharge, long now) {
        float progress = easedProgress(s, t.key(), Mth.clamp(rawCharge, 0f, 1f));
        ImpactProfile p = t.profile();
        s.crackExpire = -1;

        if (p.has(CRACKS) && ZeroConfig.SERVER.cracks.get()) growCracks(level, player, s, p.tier(), progress, now);
        if (p.has(LIGHTNING)) maybeStrike(level, player, s, p.tier(), ImpactMath.lightningChance(p.tier(), progress));
        pulseLightOrDark(level, player, s, p, progress, now);
        if (p.destructive() && progress >= TRANSFORM_SCATTERS_FROM && now % 8 == 0 && ImpactWorld.destructionAllowed(player)) {
            double strength = breakStrength();
            ImpactWorld.scatter(level, player, ImpactMath.breakRadius(p.tier()) * progress * strength,
                    ImpactMath.scaled(16 + 8 * p.tier(), strength), ImpactMath.scaled(1 + p.tier() / 2, strength));
        }
        if (progress >= TRANSFORM_STIR_MIN) {
            water(level, player, p.tier(), progress, now);
            lava(level, player, p.tier(), progress, now);
            leaves(level, player, p.tier(), progress, now);
        }
    }

    private static float easedProgress(State s, String key, float raw) {
        if (!key.equals(s.chargeKey)) {
            s.chargeKey = key;
            s.progress = raw;
        } else {
            s.progress = ImpactMath.easeCharge(s.progress, raw);
        }
        return s.progress;
    }

    private static void pulseLightOrDark(ServerLevel level, ServerPlayer player, State s, ImpactProfile p, float progress, long now) {
        if (p.has(LIGHT) && progress >= LIGHT_PULSES_FROM && now >= s.nextPulse) {
            ImpactWorld.lightPulse(level, player, p.tier(), false);
            s.nextPulse = now + (long) (14 - 8 * progress);
        } else if (p.has(DARK) && progress >= DARK_PULSES_FROM && now >= s.nextPulse) {
            ImpactWorld.darkPulse(level, player, p.tier(), false);
            s.nextPulse = now + DARK_PULSE_EVERY_TICKS;
        }
    }

    static void water(ServerLevel level, ServerPlayer player, int tier, float strength, long now) {
        if (now % 3 != 0 || !ZeroConfig.SERVER.water.get()) return;
        if (player.isInWater()) ImpactWorld.boil(level, player, strength);
        else ImpactWorld.spray(level, player.position(), 1.5 + (1.5 + tier) * strength, 3 + tier, strength);
    }

    static void lava(ServerLevel level, ServerPlayer player, int tier, float strength, long now) {
        if (now % 3 != 0 || !ZeroConfig.SERVER.lava.get()) return;
        LavaReactions.spit(level, player.position(), 1.5 + (1.5 + tier) * strength, 2 + tier, strength);
    }

    static void leaves(ServerLevel level, ServerPlayer player, int tier, float strength, long now) {
        if (Math.floorMod(now + player.getId(), 10) != 0) return;
        Leaves.shake(level, player.position().add(0, 1, 0), LeafMath.chargeRadius(tier, strength), strength);
    }

    static void charging(ServerLevel level, ServerPlayer player, StatsData data, State s, long now) {
        s.auraTicks++;
        float intensity = ImpactMath.auraIntensity(s.auraTicks);
        ImpactProfile p = ImpactLookup.current(data);
        s.crackExpire = -1;

        boolean cracksWhileCharging = p.destructive();
        if (cracksWhileCharging && ZeroConfig.SERVER.cracks.get() && intensity >= CHARGE_CRACKS_FROM) {
            growCracks(level, player, s, p.tier(), (intensity - CHARGE_CRACKS_FROM) / CHARGE_CRACKS_SPAN, now);
        }
        if (p.has(LIGHTNING) && p.tier() >= 2) maybeStrike(level, player, s, p.tier(), 0.5 * ImpactMath.lightningChance(p.tier(), intensity));
        if (p.destructive() && intensity >= CHARGE_SCATTERS_FROM && now % 10 == 0 && ImpactWorld.destructionAllowed(player)) {
            double strength = breakStrength();
            ImpactWorld.scatter(level, player, ImpactMath.breakRadius(p.tier()) * intensity * strength,
                    ImpactMath.scaled(12 + 6 * p.tier(), strength), ImpactMath.scaled(1, strength));
            if (p.tier() >= 3 && intensity >= 1f && now % 40 == 0 && !s.cracks.isEmpty() && s.crackLevel == level) {
                ImpactWorld.degrade(level, player, s.cracks.get(level.random.nextInt(s.cracks.size())).pos);
            }
        }
        if (intensity >= CHARGE_STIR_MIN || player.isUnderWater()) water(level, player, p.tier(), intensity, now);
        if (intensity >= CHARGE_STIR_MIN) {
            lava(level, player, p.tier(), intensity, now);
            leaves(level, player, p.tier(), intensity, now);
        }
    }

    static boolean reached(ServerPlayer player, String oldGroup, String oldForm, String newGroup, String newForm, boolean stack) {
        if (player == null || !player.isAlive()) return false;
        StatsData data = StatsProvider.get(StatsCapability.INSTANCE, player).orElse(null);
        if (data == null) return false;
        String race = data.getCharacter().getRaceName();
        if (!ImpactLookup.isAscent(race, oldGroup, oldForm, newGroup, newForm, stack)) return false;
        boolean firstTimeInForm = firstTime(player, data, newGroup, newForm, stack);
        PowerSense.onAscent(player);
        ImpactProfile p = ImpactLookup.forPlayer(data, newGroup, newForm, stack);
        TransformBurst.burst(player, p == null ? 1 : p.tier());
        if (p == null) return firstTimeInForm;
        if (firstTimeInForm) p = oneTierStronger(p);
        State s = state(player);
        if (ZeroConfig.SERVER.transformations.get()) {
            burst(player, s, p);
            if (firstTimeInForm) {
                s.echoAt = player.server.getTickCount() + FIRST_TIME_ECHO_TICKS;
                s.echo = p;
            }
        }
        if (ZeroConfig.SERVER.water.get()) ImpactWorld.splashRing(player.serverLevel(), player.position(), p.tier());
        if (ZeroConfig.SERVER.lava.get()) LavaReactions.erupt(player.serverLevel(), player.position(), p.tier());
        if (firstTimeInForm) FirstMoment.celebrate(player, data, newGroup, newForm, stack, p);
        return firstTimeInForm;
    }

    private static ImpactProfile oneTierStronger(ImpactProfile p) {
        return new ImpactProfile(Math.min(ImpactMath.MAX_TIER, p.tier() + 1), p.flags());
    }

    static boolean firstTime(ServerPlayer player, StatsData data, String group, String form, boolean stack) {
        var persisted = FirstForms.persisted(player);
        String key = FirstForms.key(group, form, stack);
        boolean first = FirstForms.isFirst(persisted, key, ImpactLookup.rawMastery(data, group, form, stack));
        FirstForms.mark(persisted, key);
        FirstForms.save(player, persisted);
        return first && ZeroConfig.SERVER.firstTime.get();
    }

    static void burst(ServerPlayer player, State s, ImpactProfile p) {
        ServerLevel level = player.serverLevel();
        long now = player.server.getTickCount();
        int tier = p.tier();
        if (p.has(SHOCKWAVE)) ImpactWorld.shockwaveHeardFar(level, player, p);
        if (p.has(LIGHT)) ImpactWorld.lightPulse(level, player, tier, true);
        if (p.has(DARK)) ImpactWorld.darkPulse(level, player, tier, true);
        if (p.has(LIGHTNING) && ZeroConfig.SERVER.lightning.get()) {
            for (int i = 0; i < 1 + tier / 2; i++) ImpactWorld.strikeLightning(level, player, tier);
        }
        if (p.has(CRACKS) && ZeroConfig.SERVER.cracks.get()) crackFullyAtOnce(level, player, s, tier, now);
        if (p.destructive() && ImpactWorld.destructionAllowed(player)) {
            double strength = breakStrength();
            double reach = ImpactMath.shockwaveRadius(tier) * strength;
            ImpactWorld.shatterAll(level, player, reach, ImpactMath.scaled(48 + 16 * tier, strength));
            Leaves.strip(level, player, player.position().add(0, 1.0, 0), reach, tier);
            Ceilings.loosen(level, player, player.position(), tier);
            if (p.has(CRACKS) && tier >= 3 && s.crackLevel == level) {
                float chance = tier >= 4 ? 0.75f : 0.5f;
                for (Crack c : s.cracks) if (level.random.nextFloat() < chance) ImpactWorld.degrade(level, player, c.pos);
            }
        }
    }

    private static double breakStrength() {
        return ZeroConfig.SERVER.destructionStrength.get();
    }

    private static void crackFullyAtOnce(ServerLevel level, ServerPlayer player, State s, int tier, long now) {
        moveCracksTo(s, level);
        int want = ImpactMath.maxCracks(tier);
        for (int i = 0; i < want * CRACK_PLACING_TRIES_EACH && s.cracks.size() < want; i++) addCrack(level, player, s, ImpactMath.crackRadius(tier), now);
        for (Crack c : s.cracks) c.setStage(level, ImpactMath.FULL_CRACK_STAGE);
        s.crackExpire = now + LINGER_TICKS;
    }

    private static void maybeStrike(ServerLevel level, ServerPlayer player, State s, int tier, double chance) {
        if (!ZeroConfig.SERVER.lightning.get()) return;
        if (s.lightningCooldown > 0) {
            s.lightningCooldown--;
            return;
        }
        if (level.random.nextDouble() < chance && ImpactWorld.strikeLightning(level, player, tier)) s.lightningCooldown = LIGHTNING_COOLDOWN_TICKS;
    }

    static void growCracks(ServerLevel level, ServerPlayer player, State s, int tier, float progress, long now) {
        moveCracksTo(s, level);
        int max = ImpactMath.maxCracks(tier);
        int want = Math.min(max, Math.round(max * (0.25f + 0.75f * Mth.clamp(progress, 0f, 1f))));
        if (s.cracks.size() < want && now % 2 == 0) addCrack(level, player, s, ImpactMath.crackRadius(tier), now);
        int cap = ImpactMath.crackStageCap(progress);
        for (Crack c : s.cracks) c.growToward(level, cap, now);
    }

    private static void moveCracksTo(State s, ServerLevel level) {
        if (s.crackLevel == level) return;
        clearCracks(s);
        s.crackLevel = level;
    }

    private static void addCrack(ServerLevel level, ServerPlayer player, State s, double radius, long now) {
        int slot = freeSlot(s);
        if (slot < 0) return;
        BlockPos pos = ImpactWorld.groundNear(level, player, 1.0, radius);
        if (pos == null || Crack.anyAt(s.cracks, pos)) return;
        Crack crack = new Crack(pos, slot, ImpactMath.crackId(player.getId(), slot), now);
        s.cracks.add(crack);
        crack.show(level);
    }

    private static int freeSlot(State s) {
        for (int slot = 0; slot < ImpactMath.MAX_CRACKS; slot++) {
            if (!slotTaken(s, slot)) return slot;
        }
        return -1;
    }

    private static boolean slotTaken(State s, int slot) {
        for (Crack c : s.cracks) if (c.slot == slot) return true;
        return false;
    }

    static void settle(State s, long now) {
        if (s.cracks.isEmpty()) return;
        if (s.crackExpire < 0) s.crackExpire = now + LINGER_TICKS;
        else if (now >= s.crackExpire) clearCracks(s);
    }

    static void clearCracks(State s) {
        if (s.crackLevel != null) {
            for (Crack c : s.cracks) c.erase(s.crackLevel);
        }
        s.cracks.clear();
        s.crackExpire = -1;
    }

    public static void groupShare(ServerPlayer player, int tier, float progress, long now) {
        if (!ZeroConfig.SERVER.cracks.get()) return;
        State s = state(player);
        s.crackExpire = -1;
        growCracks(player.serverLevel(), player, s, tier, progress, now);
    }

    public static void clearCracks(ServerPlayer player) {
        State s = STATES.get(player.getUUID());
        if (s != null) clearCracks(s);
    }

    public static int crackCount(ServerPlayer player) {
        State s = STATES.get(player.getUUID());
        return s == null ? 0 : s.cracks.size();
    }
}
