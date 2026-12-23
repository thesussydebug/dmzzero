package com.dmzzero.client;

import com.dmzzero.DMZZero;
import com.dmzzero.ZeroConfig;
import com.dmzzero.twin.Combined;
import com.dmzzero.twin.TwinMath;
import com.dmzzero.twin.TwinRules;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.stats.techniques.KiAttackData;
import net.minecraft.nbt.CompoundTag;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID, value = Dist.CLIENT)
public final class CombinedStats {
    private static final Map<String, Combined> COMBINED = new HashMap<>();

    private final KiAttackData first;
    private final List<KiAttackData> others;

    private CombinedStats(KiAttackData first, List<KiAttackData> others) {
        this.first = first;
        this.others = others;
    }

    public static void learn(String id, CompoundTag saved) {
        if (id.isEmpty()) COMBINED.clear();
        Combined combined = saved == null ? null : Combined.load(saved);
        if (combined != null) COMBINED.put(id, combined);
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        COMBINED.clear();
    }

    static int layers(String id) {
        return Combined.layers(COMBINED.get(id));
    }

    static CombinedStats of(KiAttackData attack) {
        return new CombinedStats(attack, parts(attack.getId()));
    }

    private static List<KiAttackData> parts(String id) {
        Combined combined = COMBINED.get(id);
        return combined == null ? List.of() : combined.parts();
    }

    CombinedStats with(KiAttackData second) {
        List<KiAttackData> all = new ArrayList<>(others);
        all.add(second);
        all.addAll(parts(second.getId()));
        return new CombinedStats(first, all);
    }

    double power() {
        double share = ZeroConfig.read(ZeroConfig.SERVER.twinDamageShare, 0.0);
        List<TwinMath.Part> parts = others.stream().map(attack -> new TwinMath.Part(TwinRules.power(attack), share)).toList();
        return TwinMath.power(TwinRules.power(first), parts, ZeroConfig.read(ZeroConfig.SERVER.twinDamageScale, 0.0));
    }

    int percent() {
        return (int) Math.round(power() * 100);
    }

    float ki() {
        StatsData stats = KiBlastKeys.stats();
        return stats == null ? 0f : (float) kiOver(first.getCalculatedCost(stats));
    }

    double kiOver(double own) {
        StatsData stats = KiBlastKeys.stats();
        return stats == null ? own : own + addedKi(stats, own);
    }

    private double addedKi(StatsData stats, double own) {
        double share = ZeroConfig.read(ZeroConfig.SERVER.twinKiShare, 0.0), costliest = own, sum = 0;
        for (KiAttackData attack : others) {
            double price = attack.getCalculatedCost(stats);
            sum += TwinMath.added(costliest, price, share);
            costliest = Math.max(costliest, price);
        }
        return sum;
    }

    int cooldown() {
        return others.stream().mapToInt(KiAttackData::getActualCooldown).reduce(first.getActualCooldown(), Math::max);
    }

    private static CombinedStats saved(String id) {
        if (!COMBINED.containsKey(id) || !CombinePicks.joining()) return null;
        KiAttackData attack = CombinePicks.known(id);
        return attack == null ? null : of(attack);
    }

    public static int shownDamage(String id, int own) {
        CombinedStats stats = saved(id);
        StatsData data = KiBlastKeys.stats();
        return stats == null || data == null ? own : (int) (data.getKiDamage() * stats.power());
    }

    public static double shownKi(String id, double own) {
        CombinedStats stats = saved(id);
        StatsData data = KiBlastKeys.stats();
        return stats == null || data == null ? own : own + stats.addedKi(data, stats.first.getCalculatedCost(data));
    }

    public static int shownCooldown(String id, int own) {
        CombinedStats stats = saved(id);
        return stats == null ? own : Math.max(own, stats.cooldown());
    }
}
