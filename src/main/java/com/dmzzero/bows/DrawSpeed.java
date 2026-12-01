package com.dmzzero.bows;

import com.dmzzero.DMZZero;
import com.dmzzero.ZeroConfig;
import com.dmzzero.climb.SpeedBoost;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BowItem;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID)
public final class DrawSpeed {
    private DrawSpeed() {
    }

    @SubscribeEvent
    public static void onUseTick(LivingEntityUseItemEvent.Tick event) {
        if (!(event.getEntity() instanceof Player archer) || !(event.getItem().getItem() instanceof BowItem)) return;
        int extra = DrawMath.extra(archer.tickCount, SpeedBoost.of(archer, ZeroConfig.SERVER.drawSpeed, ZeroConfig.SERVER.drawMaxBoost));
        if (extra > 0) event.setDuration(Math.max(1, event.getDuration() - extra));
    }
}
