package com.dmzzero.beam;

import com.dmzzero.DMZZero;
import com.dmzzero.KillTp;
import com.dmzzero.ZeroConfig;
import com.dragonminez.common.init.entities.ki.KiWaveEntity;
import com.dragonminez.common.stats.StatsCapability;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.stats.StatsProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID)
public final class SharedKills {
    private static int paid;
    private static int lastTp;

    private SharedKills() {
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide() || !(event.getSource().getDirectEntity() instanceof KiWaveEntity beam)) return;
        if (!(event.getSource().getEntity() instanceof ServerPlayer killer)) return;
        CombinedBeams.Group group = CombinedBeams.groupOf(beam);
        if (group == null || group.leader() != beam || !paysKillTp(victim)) return;
        int tp = BeamMath.killShare(KillTp.of(victim), ZeroConfig.SERVER.beamKillShare.get());
        if (tp <= 0) return;
        for (KiWaveEntity helper : group.helpers()) {
            if (helper.getOwner() instanceof ServerPlayer p && p != killer && p != victim) pay(p, killer, tp);
        }
    }

    private static boolean paysKillTp(LivingEntity victim) {
        return victim instanceof Mob || victim instanceof Player;
    }

    private static void pay(ServerPlayer helper, ServerPlayer killer, int tp) {
        StatsData data = StatsProvider.get(StatsCapability.INSTANCE, helper).orElse(null);
        if (data == null || !data.getStatus().isHasCreatedCharacter()) return;
        int gained = KillTp.pay(helper, data, tp);
        if (gained <= 0) return;
        paid++;
        lastTp = gained;
        helper.displayClientMessage(Component.translatableWithFallback("message.dmzzero.beams.sharedKill", "You share %s's kill. +%s TP",
                killer.getGameProfile().getName(), gained), true);
    }

    public static int paid() {
        return paid;
    }

    public static int lastTp() {
        return lastTp;
    }
}
