package com.dmzzero.twin;

import com.dmzzero.DMZZero;
import com.dmzzero.ZeroConfig;
import com.dmzzero.callout.TechniqueNames;
import com.dmzzero.charge.ChargeCancel;
import com.dmzzero.charge.OwnKi;
import com.dmzzero.compat.OverhaulKi;
import com.dmzzero.cooldown.CooldownList;
import com.dmzzero.kishare.TossMath;
import com.dmzzero.network.TwinChannel;
import com.dmzzero.network.TwinChargeS2C;
import com.dmzzero.network.TwinNoteS2C;
import com.dmzzero.status.TickCost;
import com.dragonminez.common.config.ConfigManager;
import com.dragonminez.common.events.DMZEvent;
import com.dragonminez.common.init.entities.ki.AbstractKiProjectile;
import com.dragonminez.common.init.entities.ki.KiWaveEntity;
import com.dragonminez.common.network.StatsDeltaSync;
import com.dragonminez.common.passives.ClassPassives;
import com.dragonminez.common.stats.StatsCapability;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.stats.StatsProvider;
import com.dragonminez.common.stats.techniques.KiAttackData;
import com.dragonminez.common.stats.techniques.TechniqueData;
import com.dragonminez.common.stats.techniques.Techniques;
import net.minecraft.Util;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraftforge.common.MinecraftForge;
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
import java.util.function.ToDoubleFunction;

@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID)
public final class TwinCharge {
    private static final String K = "message.dmzzero.twin.";
    private static final int CREATIVE_COOLDOWN = 60;
    private static final int LONGEST_WAIT = 10;
    private static final float CHARGE_VOLUME = 0.7f;
    private static final long REFUSAL_MILLIS = 250;
    private static final TossMath.Cooldowns REFUSALS = new TossMath.Cooldowns();
    private static final Map<UUID, Twin> TWINS = new HashMap<>();
    private static final int COST = TickCost.id("beams.twin", TWINS::size);
    private static int fired;

    private static final class Twin {
        final KiAttackData first;
        final String look;
        final List<Joined> joined = new ArrayList<>();
        List<AbstractKiProjectile> shots = List.of();
        int layers;
        int waited;
        float charged;
        float grown = 1f;
        int told = -1;

        Twin(KiAttackData first, String look, int layers, float charged) {
            this.first = first;
            this.look = look;
            this.layers = layers;
            this.charged = charged;
        }
    }

    private TwinCharge() {
    }

    public static void tap(ServerPlayer player, int slot) {
        String result = request(player, slot);
        StatsData data = data(player);
        if (data == null) return;
        switch (result) {
            case "first" -> refuse(player, "kind", "%s can't be combined with another attack.", data.getTechniques().getChargingTechniqueId());
            case "second" -> refuse(player, "kind", "%s can't be combined with another attack.", data.getTechniques().getEquippedSlots()[slot]);
            case "cooldown" -> refuse(player, "cooldown", "%s is still on cooldown.", data.getTechniques().getEquippedSlots()[slot]);
            case "ki" -> refuse(player, "ki", "Not enough ki to add %s.", data.getTechniques().getEquippedSlots()[slot]);
            case "limit" -> refuse(player, "limit", "%s can't take another attack.", data.getTechniques().getChargingTechniqueId());
            case "combined" -> refuse(player, "combined", "%s is already a combined attack.", data.getTechniques().getEquippedSlots()[slot]);
            default -> {
            }
        }
    }

    private static void refuse(ServerPlayer player, String key, String english, String techniqueId) {
        long now = Util.getMillis();
        if (REFUSALS.remaining(player.getUUID(), now) > 0) return;
        REFUSALS.start(player.getUUID(), now, REFUSAL_MILLIS);
        TwinChannel.send(player, new TwinNoteS2C(Component.translatableWithFallback(K + key, english, TechniqueNames.realName(player, techniqueId))));
    }

    public static String request(ServerPlayer player, int slot) {
        if (!ZeroConfig.SERVER.twinBeam.get()) return "off";
        if (!player.isAlive() || player.isSpectator()) return "cannot";
        StatsData data = data(player);
        if (data == null || !data.getStatus().isHasCreatedCharacter() || data.getStatus().isStunned()) return "cannot";
        Techniques techniques = data.getTechniques();
        if (!techniques.isTechniqueCharging()) return "not_charging";
        TechniqueData first = techniques.getUnlockedTechniques().get(techniques.getChargingTechniqueId()), second = inSlot(techniques, slot);
        if (first == null || second == null) return "empty";
        Twin twin = TWINS.get(player.getUUID());
        if (first == second || twin != null && twin.joined.stream().anyMatch(j -> j.attack == second)) return "same";
        if (!TwinRules.carries(first)) return "first";
        if (!TwinRules.joins(second)) return "second";
        Combined saved = CombinedAttacks.of(player, second.getId());
        int layers = twin == null ? 0 : twin.layers, limit = CombineCraft.rules().limit();
        if (!TwinMath.fits(layers, 0, limit)) return "limit";
        if (!TwinMath.fits(layers, Combined.layers(saved), limit)) return "combined";
        if (data.getCooldowns().hasCooldown(cooldown(second))) return "cooldown";
        List<AbstractKiProjectile> shots = OwnKi.charging(player, first.getId());
        if (shots.isEmpty()) return "no_shot";
        double least = added(costliest(player, data, (KiAttackData) first, twin), price(player, data, (KiAttackData) second)) * TwinMath.LEAST / TwinMath.FULL;
        if (least > 0 && spare(player, data, (KiAttackData) first, techniques.getTechniqueChargePercent(), 0f) < least * tax(data)) return "ki";
        if (twin == null) twin = new Twin((KiAttackData) first, first.getId(), 0, techniques.getTechniqueChargePercent());
        TWINS.put(player.getUUID(), twin);
        join(player, twin, shots, (KiAttackData) second, saved);
        return "ok";
    }

    private static TechniqueData inSlot(Techniques techniques, int slot) {
        String[] slots = techniques.getEquippedSlots();
        return slot < 0 || slot >= slots.length ? null : techniques.getUnlockedTechniques().get(slots[slot]);
    }

    public static String cooldown(TechniqueData technique) {
        return CooldownList.TECHNIQUE + technique.getId();
    }

    private static void join(ServerPlayer player, Twin twin, List<AbstractKiProjectile> shots, KiAttackData second, Combined saved) {
        twin.layers = TwinMath.layers(twin.layers, Combined.layers(saved));
        twin.shots = shots;
        List<KiAttackData> parts = saved == null ? List.of() : saved.parts();
        twin.joined.add(new Joined(second, true, parts.stream().mapToInt(KiAttackData::getActualCooldown).reduce(second.getActualCooldown(), Math::max)));
        parts.forEach(part -> twin.joined.add(new Joined(part, false, 0)));
        for (AbstractKiProjectile shot : shots) {
            shot.setColors(twin.first.getColorExterior(), second.getColorExterior(), second.getColorOutline());
            TechniqueNames.join(player, shot, second.getId());
        }
        chargeSound(player, second);
    }

    private static void chargeSound(ServerPlayer player, KiAttackData attack) {
        player.serverLevel().playSound(null, player.getX(), player.getY(), player.getZ(), TwinSounds.charge(attack.getId()), SoundSource.PLAYERS, CHARGE_VOLUME, 1f);
    }

    @SubscribeEvent
    public static void onCast(DMZEvent.KiAttackCastEvent event) {
        if (!(event.getPlayer() instanceof ServerPlayer player) || event.getKiAttack() == null) return;
        if (TWINS.remove(player.getUUID()) != null) TwinChannel.send(player, TwinChargeS2C.GONE);
        if (!ZeroConfig.SERVER.twinBeam.get() || !TwinRules.carries(event.getKiAttack())) return;
        Combined saved = CombinedAttacks.of(player, event.getKiAttack().getId());
        if (saved == null) return;
        Twin twin = new Twin(event.getKiAttack(), saved.shape(), saved.layers(), 0f);
        saved.parts().forEach(part -> twin.joined.add(new Joined(part, false, part.getActualCooldown())));
        TWINS.put(player.getUUID(), twin);
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || TWINS.isEmpty()) return;
        long start = TickCost.start();
        TWINS.entrySet().removeIf(e -> !step(event.getServer(), e.getKey(), e.getValue()));
        TickCost.add(COST, start);
    }

    private static boolean step(MinecraftServer server, UUID who, Twin twin) {
        ServerPlayer player = server.getPlayerList().getPlayer(who);
        if (player == null) return false;
        if (step(player, twin)) return true;
        TwinChannel.send(player, TwinChargeS2C.GONE);
        return false;
    }

    private static boolean step(ServerPlayer player, Twin twin) {
        StatsData data = data(player);
        if (data == null || !player.isAlive()) return false;
        Techniques techniques = data.getTechniques();
        if (!techniques.isTechniqueCharging() || !twin.first.getId().equals(techniques.getChargingTechniqueId())) return false;
        if (twin.shots.isEmpty() && !found(player, twin)) return ++twin.waited < LONGEST_WAIT;
        if (twin.shots.stream().allMatch(AbstractKiProjectile::isRemoved)) return false;
        follow(player, data, twin, techniques.getTechniqueChargePercent());
        grow(data, twin);
        tell(player, twin);
        return true;
    }

    private static boolean found(ServerPlayer player, Twin twin) {
        twin.shots = OwnKi.charging(player, twin.first.getId());
        if (twin.shots.isEmpty()) return false;
        chargeSound(player, twin.joined.get(0).attack);
        return true;
    }

    private static void follow(ServerPlayer player, StatsData data, Twin twin, float now) {
        float step = now - twin.charged, goal = TwinMath.goal(now, OverhaulKi.mostCharge());
        double due = due(player, data, twin, goal), paidShare = due > 0 ? spare(player, data, twin.first, now, step) / due : 1;
        charge(player, data, twin, now, joined -> TwinMath.paced(joined.percent, TwinMath.next(joined.percent, twin.charged, now), paidShare, goal, step, goal - now));
        twin.charged = now;
    }

    private static double due(ServerPlayer player, StatsData data, Twin twin, float goal) {
        double costliest = price(player, data, twin.first), due = 0;
        for (Joined joined : twin.joined) {
            double price = price(player, data, joined.attack);
            due += TwinMath.cost(added(costliest, price), KiAttackData.costMultiplier(joined.percent), KiAttackData.costMultiplier(goal));
            costliest = Math.max(costliest, price);
        }
        return due * tax(data);
    }

    private static void charge(ServerPlayer player, StatsData data, Twin twin, float percent, ToDoubleFunction<Joined> next) {
        float step = percent - twin.charged;
        double costliest = price(player, data, twin.first);
        for (Joined joined : twin.joined) {
            double price = price(player, data, joined.attack);
            charge(player, data, joined, (float) next.applyAsDouble(joined), added(costliest, price), spare(player, data, twin.first, percent, step));
            costliest = Math.max(costliest, price);
        }
    }

    private static void charge(ServerPlayer player, StatsData data, Joined joined, float next, double price, double spare) {
        if (next <= joined.percent) return;
        if (!player.isCreative()) {
            float owed = joined.owed + TwinMath.cost(price, KiAttackData.costMultiplier(joined.percent), KiAttackData.costMultiplier(next));
            int whole = (int) owed;
            if (whole > 0) {
                if (whole * tax(data) > spare) return;
                data.getResources().removeEnergy(whole);
                ChargeCancel.bought(player, data, whole);
            }
            joined.owed = owed - whole;
        }
        joined.percent = next;
    }

    private static double price(ServerPlayer player, StatsData data, KiAttackData attack) {
        return OverhaulKi.price(player, data, attack) * data.getKiAttackCostModifier();
    }

    private static double added(double costliest, double price) {
        return TwinMath.added(costliest, price, ZeroConfig.SERVER.twinKiShare.get());
    }

    private static double costliest(ServerPlayer player, StatsData data, KiAttackData first, Twin twin) {
        double most = price(player, data, first);
        if (twin != null) for (Joined joined : twin.joined) most = Math.max(most, price(player, data, joined.attack));
        return most;
    }

    private static double spare(ServerPlayer player, StatsData data, KiAttackData first, float percent, float step) {
        if (player.isCreative()) return Double.MAX_VALUE;
        float most = OverhaulKi.mostCharge(), reach = TwinMath.reach(percent, most), left = TwinMath.goal(percent, most) - percent;
        double needed = TwinMath.firstNeeds(price(player, data, first), KiAttackData.costMultiplier(percent), KiAttackData.costMultiplier(reach)) * tax(data);
        return TwinMath.spare(data.getResources().getCurrentEnergy(), needed, TwinMath.regained(data.getEnergyRegenPerSecond(false), step, left));
    }

    private static double tax(StatsData data) {
        return data.getStatus().isSurgeActive() ? ConfigManager.getCombatConfig().getSurgeKiCostMultiplier() : 1;
    }

    private static void grow(StatsData data, Twin twin) {
        float growth = 1f;
        for (Joined joined : twin.joined) {
            growth += TwinMath.growth(joined.percent, size(data, twin.first), size(data, joined.attack), ZeroConfig.SERVER.twinSizeShare.get());
        }
        if (growth == twin.grown) return;
        for (AbstractKiProjectile shot : twin.shots) {
            shot.setSize(shot.getSize() * growth / twin.grown);
            if (shot instanceof KiWaveEntity wave) wave.setCastSize(wave.getCastSize() * growth / twin.grown);
        }
        twin.grown = growth;
    }

    private static float size(StatsData data, KiAttackData attack) {
        return attack.resolveCastSize(data) / KiAttackData.getDefaultSizeForType(attack.getKiType());
    }

    private static void tell(ServerPlayer player, Twin twin) {
        int now = (int) percent(twin);
        if (now == twin.told) return;
        TwinChannel.send(player, new TwinChargeS2C(twin.joined.get(twin.joined.size() - 1).attack.getColorExterior(), now));
        twin.told = now;
    }

    private static float percent(Twin twin) {
        float sum = 0f;
        for (Joined joined : twin.joined) sum += joined.percent;
        return sum / twin.joined.size();
    }

    @SubscribeEvent
    public static void onKiFire(DMZEvent.KiAttackFireEvent event) {
        if (!(event.getPlayer() instanceof ServerPlayer player) || event.getKiAttack() == null) return;
        Twin twin = TWINS.get(player.getUUID());
        if (twin == null || !twin.first.getId().equals(event.getKiAttack().getId())) return;
        TWINS.remove(player.getUUID());
        List<AbstractKiProjectile> shots = twin.shots.stream().filter(s -> !s.isRemoved()).toList();
        if (shots.isEmpty()) return;
        settle(player, event, twin);
        List<Joined> charged = twin.joined.stream().filter(j -> TwinMath.counts(j.percent)).toList();
        if (charged.isEmpty()) return;
        strengthen(event, twin, shots, charged);
        fired++;
        int firstTicks = event.getCooldownTicks();
        for (Joined joined : charged) {
            if (joined.tapped) startCooldown(player, event, joined);
            else if (!player.isCreative()) lengthenCooldown(event, firstTicks, joined);
        }
    }

    private static void settle(ServerPlayer player, DMZEvent.KiAttackFireEvent event, Twin twin) {
        float percent = event.getChargeMultiplier() * TwinMath.FULL;
        charge(player, event.getStatsData(), twin, percent, joined -> percent * TwinMath.share(joined.percent, twin.charged));
        for (Joined joined : twin.joined) joined.share = TwinMath.share(joined.percent, percent);
    }

    private static void strengthen(DMZEvent.KiAttackFireEvent event, Twin twin, List<AbstractKiProjectile> shots, List<Joined> charged) {
        StatsData data = event.getStatsData();
        double firstPower = power(data, event.getKiAttack()), share = ZeroConfig.SERVER.twinDamageShare.get();
        List<TwinMath.Part> parts = charged.stream().map(j -> new TwinMath.Part(power(data, j.attack), share * j.share)).toList();
        double power = TwinMath.power(firstPower, parts, ZeroConfig.SERVER.twinDamageScale.get());
        for (AbstractKiProjectile shot : shots) {
            float added = (float) TwinMath.damage(shot.getKiDamage(), firstPower, power);
            shot.setKiDamage(shot.getKiDamage() + added);
            TwinFire.add(shot, twin.first, charged, added, TwinSounds.fire(twin.look));
        }
    }

    private static double power(StatsData data, KiAttackData attack) {
        return TwinRules.power(attack) * ClassPassives.get(data).kiDamageMultiplier(data, attack);
    }

    private static void startCooldown(ServerPlayer player, DMZEvent.KiAttackFireEvent event, Joined joined) {
        float charge = event.getChargeMultiplier() * joined.share;
        int ticks = player.isCreative() ? CREATIVE_COOLDOWN : Math.max(1, (int) Math.ceil(joined.cooldown * charge));
        StatsData data = event.getStatsData();
        DMZEvent.KiAttackFireEvent own = new DMZEvent.KiAttackFireEvent(player, data, joined.attack, charge, ticks);
        MinecraftForge.EVENT_BUS.post(own);
        data.getCooldowns().setCooldown(cooldown(joined.attack), Math.max(1, own.getCooldownTicks()));
        StatsDeltaSync.markDirty(player);
    }

    private static void lengthenCooldown(DMZEvent.KiAttackFireEvent event, int firstTicks, Joined joined) {
        int ticks = TwinMath.cooldown(firstTicks, event.getKiAttack().getActualCooldown(), joined.cooldown, joined.share);
        event.setCooldownTicks(Math.max(event.getCooldownTicks(), ticks));
    }

    private static StatsData data(ServerPlayer player) {
        return StatsProvider.get(StatsCapability.INSTANCE, player).orElse(null);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        TWINS.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        TWINS.clear();
        REFUSALS.clear();
    }

    public static boolean advance(ServerPlayer player) {
        Twin twin = TWINS.get(player.getUUID());
        if (twin == null) return false;
        if (step(player, twin)) return true;
        TWINS.remove(player.getUUID());
        return false;
    }

    public static float percent(ServerPlayer player) {
        Twin twin = TWINS.get(player.getUUID());
        return twin == null ? -1f : percent(twin);
    }

    public static int fired() {
        return fired;
    }
}
