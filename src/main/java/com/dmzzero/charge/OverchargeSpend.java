package com.dmzzero.charge;

import com.dmzzero.DMZZero;
import com.dmzzero.ZeroConfig;
import com.dragonminez.common.events.DMZEvent;
import com.dragonminez.common.init.entities.ki.AbstractKiProjectile;
import com.dragonminez.common.network.StatsDeltaSync;
import com.dragonminez.common.stats.StatsCapability;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.stats.StatsProvider;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID)
public final class OverchargeSpend {
    private static final double SEARCH = 48;
    private static int spent;
    private static float lastBonus;

    private OverchargeSpend() {
    }

    @SubscribeEvent
    public static void onKiFire(DMZEvent.KiAttackFireEvent event) {
        if (!(event.getPlayer() instanceof ServerPlayer player) || event.getKiAttack() == null) return;
        spend(player, event.getStatsData(), event.getKiAttack().getId());
    }

    public static float spend(ServerPlayer player, StatsData data, String techniqueId) {
        if (!ZeroConfig.SERVER.overchargeSpend.get() || data == null || techniqueId == null || bonus(data) <= 0f) return 0f;
        AbstractKiProjectile shot = newest(player, techniqueId);
        if (shot == null) return 0f;
        float bonus = take(player, data);
        shot.setKiDamage(shot.getKiDamage() * (1f + bonus));
        return bonus;
    }

    public static float spendCharged(ServerPlayer player) {
        if (!ZeroConfig.SERVER.overchargeSpendCharged.get()) return 0f;
        StatsData data = StatsProvider.get(StatsCapability.INSTANCE, player).orElse(null);
        return data == null ? 0f : take(player, data);
    }

    private static float bonus(StatsData data) {
        if (!ZeroConfig.SERVER.overcharge.get()) return 0f;
        return OverchargeMath.spendBonus(data.getResources().getCurrentEnergy(), KiOvercharge.normalMax(data),
                ZeroConfig.SERVER.overchargeSpendDamage.get());
    }

    private static float take(ServerPlayer player, StatsData data) {
        float bonus = bonus(data);
        if (bonus <= 0f) return 0f;
        data.getResources().setCurrentEnergy(KiOvercharge.normalMax(data));
        StatsDeltaSync.markDirty(player);
        spent++;
        lastBonus = bonus;
        return bonus;
    }

    private static AbstractKiProjectile newest(ServerPlayer player, String techniqueId) {
        AABB area = player.getBoundingBox().inflate(SEARCH);
        AbstractKiProjectile newest = null;
        for (AbstractKiProjectile shot : player.serverLevel().getEntitiesOfClass(AbstractKiProjectile.class, area,
                s -> player.getUUID().equals(s.getOwnerUUID()) && techniqueId.equals(s.getTechniqueId()))) {
            if (newest == null || shot.tickCount < newest.tickCount) newest = shot;
        }
        return newest;
    }

    public static int spent() {
        return spent;
    }

    public static float lastBonus() {
        return lastBonus;
    }
}
