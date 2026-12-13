package com.dmzzero.bows;

import com.dmzzero.DMZZero;
import com.dmzzero.ZeroConfig;
import com.dragonminez.common.stats.StatsCapability;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.stats.StatsProvider;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.ThrownTrident;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID)
public final class ArrowStrength {
    private static final ShotMath.Gate GATE = new ShotMath.Gate();

    private ArrowStrength() {
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onHurt(LivingHurtEvent event) {
        if (!(event.getSource().getDirectEntity() instanceof AbstractArrow arrow) || arrow instanceof ThrownTrident) return;
        if (!(event.getSource().getEntity() instanceof ServerPlayer archer) || !ZeroConfig.SERVER.arrowStrength.get()) return;
        double bonus = bonus(archer, arrow.getDeltaMovement().length());
        if (bonus > 0 && GATE.take(event.getEntity().getId(), archer.server.getTickCount())) event.setAmount((float) (event.getAmount() + bonus));
    }

    public static double bonus(Player archer, double speed) {
        StatsData data = StatsProvider.get(StatsCapability.INSTANCE, archer).orElse(null);
        if (data == null || !data.getStatus().isHasCreatedCharacter()) return 0;
        return ShotMath.bonus(data.getMeleeDamage(), ZeroConfig.SERVER.arrowStrengthShare.get(), speed);
    }

    @SubscribeEvent
    public static void onStopped(ServerStoppedEvent event) {
        GATE.clear();
    }
}
