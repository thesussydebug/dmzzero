package com.dmzzero.client;

import com.dmzzero.DMZZero;
import com.dmzzero.ZeroRegistry;
import com.dragonminez.common.init.MainFluids;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import net.minecraftforge.client.extensions.common.IClientFluidTypeExtensions;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class BottleTint {
    private static final int UNTINTED = -1;

    private BottleTint() {
    }

    @SubscribeEvent
    public static void onItemColors(RegisterColorHandlersEvent.Item event) {
        int liquid = IClientFluidTypeExtensions.of(MainFluids.SOURCE_HEALING.get()).getTintColor();
        event.register((stack, layer) -> layer == 0 ? liquid : UNTINTED, ZeroRegistry.HEALING_BOTTLE.get());
    }
}
