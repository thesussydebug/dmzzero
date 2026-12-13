package com.dmzzero.sense;

import com.dmzzero.DMZZero;
import com.dmzzero.ZeroConfig;
import com.dmzzero.kishare.TossMath;
import com.dragonminez.common.config.ConfigManager;
import com.dragonminez.common.init.MainItems;
import com.dragonminez.common.stats.StatsCapability;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.stats.StatsProvider;
import com.dragonminez.server.events.players.statuseffect.RelicItemsStatusHandler;
import net.minecraft.SharedConstants;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import top.theillusivec4.curios.api.event.CurioChangeEvent;

@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID)
public final class DemonEyeSense {
    static final String SLOT = "head_tech";
    private static final TossMath.Cooldowns WAITS = new TossMath.Cooldowns();
    private static Boolean testOn;

    private DemonEyeSense() {
    }

    public static void setTestOn(Boolean on) {
        testOn = on;
    }

    public static void resetWait(ServerPlayer player) {
        WAITS.start(player.getUUID(), 0, 0);
    }

    public static boolean putOn(boolean was, boolean on, boolean bonusActive, double multiplier, boolean waiting) {
        return on && !was && !bonusActive && multiplier > 1 && !waiting;
    }

    @SubscribeEvent
    public static void onCurioChange(CurioChangeEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && SLOT.equals(event.getIdentifier())) {
            changed(player, event.getFrom(), event.getTo());
        }
    }

    public static boolean changed(ServerPlayer player, ItemStack from, ItemStack to) {
        if (!on()) return false;
        StatsData data = StatsProvider.get(StatsCapability.INSTANCE, player).orElse(null);
        if (data == null || !data.getStatus().isHasCreatedCharacter()) return false;
        long now = player.server.getTickCount();
        boolean waiting = WAITS.remaining(player.getUUID(), now) > 0;
        if (!putOn(isEye(from), isEye(to), RelicItemsStatusHandler.isDemonEyeActive(data), multiplier(), waiting)) return false;
        WAITS.start(player.getUUID(), now, (long) ZeroConfig.SERVER.senseEyeWait.get() * SharedConstants.TICKS_PER_SECOND);
        PowerSense.onAscent(player);
        return true;
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        WAITS.clear();
    }

    private static boolean on() {
        return testOn != null ? testOn : ZeroConfig.SERVER.senseEye.get();
    }

    private static boolean isEye(ItemStack stack) {
        return stack.is(MainItems.DEMON_EYE.get());
    }

    private static double multiplier() {
        Double m = ConfigManager.getServerConfig().getGameplay().getDemonEyeMultiplier();
        return m == null ? 1 : m;
    }
}
