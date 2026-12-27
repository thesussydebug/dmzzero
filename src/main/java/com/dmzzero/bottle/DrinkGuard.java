package com.dmzzero.bottle;

import com.dmzzero.DMZZero;
import com.dragonminez.common.init.MainEffects;
import com.dragonminez.common.stats.StatsCapability;
import com.dragonminez.common.stats.StatsProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID)
public final class DrinkGuard {
    private DrinkGuard() {
    }

    @SubscribeEvent
    public static void onStart(LivingEntityUseItemEvent.Start event) {
        if (!(event.getItem().getItem() instanceof HealingBottle) || !(event.getEntity() instanceof Player player)) return;
        if (helpless(player)) event.setCanceled(true);
    }

    private static boolean helpless(Player player) {
        return player.hasEffect(MainEffects.STUN.get())
                || StatsProvider.get(StatsCapability.INSTANCE, player).map(data -> data.getStatus().isKnockedDown()).orElse(false);
    }
}
