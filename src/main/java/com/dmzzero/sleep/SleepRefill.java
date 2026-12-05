package com.dmzzero.sleep;

import com.dmzzero.DMZZero;
import com.dmzzero.ZeroConfig;
import com.dragonminez.common.network.StatsDeltaSync;
import com.dragonminez.common.stats.StatsCapability;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.stats.StatsProvider;
import com.dragonminez.common.stats.character.Resources;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.level.SleepFinishedTimeEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID)
public final class SleepRefill {
    private SleepRefill() {
    }

    @SubscribeEvent
    public static void onSleepFinished(SleepFinishedTimeEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !ZeroConfig.SERVER.sleepRefill.get()) return;
        for (ServerPlayer player : level.players()) {
            if (player.isSleepingLongEnough()) refill(player);
        }
    }

    public static boolean refill(ServerPlayer player) {
        StatsData data = StatsProvider.get(StatsCapability.INSTANCE, player).orElse(null);
        if (data == null || !data.getStatus().isHasCreatedCharacter()) return false;
        Resources resources = data.getResources();
        boolean tired = resources.getCurrentEnergy() < data.getMaxEnergy() || resources.getCurrentStamina() < data.getMaxStamina();
        if (!tired) return false;
        resources.setCurrentEnergy(Math.max(resources.getCurrentEnergy(), data.getMaxEnergy()));
        resources.setCurrentStamina(Math.max(resources.getCurrentStamina(), data.getMaxStamina()));
        StatsDeltaSync.markDirty(player);
        player.displayClientMessage(Component.translatableWithFallback("message.dmzzero.sleep.rested",
                "You wake up rested: ki and stamina are full.").withStyle(ChatFormatting.GRAY), true);
        return true;
    }
}
