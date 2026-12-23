package com.dmzzero.kishare;

import com.dmzzero.ZeroConfig;
import com.dmzzero.compat.OverhaulKi;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.stats.techniques.KiAttackData;
import com.dragonminez.common.stats.techniques.Techniques;
import net.minecraft.server.level.ServerPlayer;

final class TossCharge {
    private static final double DMZ_PRICE_SHARE = 0.5;
    static final Bought NONE = new Bought(0f, 0f);

    record Bought(float spent, float added) {
    }

    private TossCharge() {
    }

    static Bought buy(ServerPlayer player, StatsData data, float ki) {
        if (!ZeroConfig.SERVER.tossIntoCharge.get() || !(ki > 0f)) return NONE;
        Techniques techniques = data.getTechniques();
        String id = techniques.getChargingTechniqueId();
        if (!techniques.isTechniqueCharging() || id == null || id.isEmpty()) return NONE;
        if (!(techniques.getUnlockedTechniques().get(id) instanceof KiAttackData attack)) return NONE;
        float limit = techniques.isChargeHolding() && !attack.isInstantCast() ? KiAttackData.OVERCHARGE_MAX_PERCENT : TossMath.FULL_CHARGE;
        double fullPrice = DMZ_PRICE_SHARE * OverhaulKi.price(player, data, attack) * data.getKiAttackCostModifier();
        float before = techniques.getTechniqueChargePercent();
        float after = TossMath.chargeAfter(before, ki, fullPrice, limit);
        if (!(after > before)) return NONE;
        float spent = after >= limit ? Math.min(ki, TossMath.price(before, after, fullPrice)) : ki;
        techniques.setTechniqueChargePercent(after);
        return new Bought(spent, after - before);
    }
}
