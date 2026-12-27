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
import net.minecraft.network.chat.MutableComponent;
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
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        for (ServerPlayer player : level.players()) {
            if (player.isSleepingLongEnough()) refill(player);
        }
    }

    public static boolean refill(ServerPlayer player) {
        StatsData data = StatsProvider.get(StatsCapability.INSTANCE, player).orElse(null);
        if (data == null || !data.getStatus().isHasCreatedCharacter()) return false;
        boolean healed = heal(player);
        boolean rested = rest(player, data);
        if (!healed && !rested) return false;
        player.displayClientMessage(line(healed, rested).withStyle(ChatFormatting.GRAY), true);
        return true;
    }

    private static boolean heal(ServerPlayer player) {
        double share = ZeroConfig.SERVER.sleepHealShare.get();
        float before = player.getHealth();
        if (share <= 0 || before >= player.getMaxHealth()) return false;
        player.heal((float) (player.getMaxHealth() * share));
        return player.getHealth() > before;
    }

    private static boolean rest(ServerPlayer player, StatsData data) {
        if (!ZeroConfig.SERVER.sleepRefill.get()) return false;
        Resources resources = data.getResources();
        boolean tired = resources.getCurrentEnergy() < data.getMaxEnergy() || resources.getCurrentStamina() < data.getMaxStamina();
        if (!tired) return false;
        resources.setCurrentEnergy(Math.max(resources.getCurrentEnergy(), data.getMaxEnergy()));
        resources.setCurrentStamina(Math.max(resources.getCurrentStamina(), data.getMaxStamina()));
        StatsDeltaSync.markDirty(player);
        return true;
    }

    private static MutableComponent line(boolean healed, boolean rested) {
        if (!rested) return Component.translatableWithFallback("message.dmzzero.sleep.healed", "You wake up healed.");
        if (!healed) {
            return Component.translatableWithFallback("message.dmzzero.sleep.rested", "You wake up rested: ki and stamina are full.");
        }
        return Component.translatableWithFallback("message.dmzzero.sleep.both", "You wake up healed and rested: ki and stamina are full.");
    }
}
