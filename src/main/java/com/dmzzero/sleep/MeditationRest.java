package com.dmzzero.sleep;

import com.dmzzero.DMZZero;
import com.dmzzero.ZeroConfig;
import com.dragonminez.common.stats.StatsCapability;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.stats.StatsProvider;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraftforge.event.entity.player.PlayerSpawnPhantomsEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID)
public final class MeditationRest {
    private static final String SKILL = "meditation";

    private MeditationRest() {
    }

    @SubscribeEvent
    public static void onSpawnPhantoms(PlayerSpawnPhantomsEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || event.getResult() != Event.Result.DEFAULT) return;
        if (!ZeroConfig.SERVER.meditationRest.get()) return;
        StatsData data = StatsProvider.get(StatsCapability.INSTANCE, player).orElse(null);
        if (data == null || !data.getStatus().isHasCreatedCharacter()) return;
        int awake = player.getStats().getValue(Stats.CUSTOM.get(Stats.TIME_SINCE_REST));
        if (RestMath.rested(awake, data.getSkills().getSkillLevel(SKILL), ZeroConfig.SERVER.meditationNights.get())) {
            event.setResult(Event.Result.DENY);
        }
    }
}
