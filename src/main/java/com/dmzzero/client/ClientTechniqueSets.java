package com.dmzzero.client;

import com.dmzzero.DMZZero;
import com.dmzzero.network.TechniqueSetC2S;
import com.dmzzero.network.ZeroNetwork;
import com.dmzzero.technique.TechniqueSetMath;
import com.dmzzero.technique.TechniqueSets;
import com.dragonminez.common.stats.StatsCapability;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.stats.StatsProvider;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;

@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID, value = Dist.CLIENT)
public final class ClientTechniqueSets {
    private static CompoundTag sets;

    private ClientTechniqueSets() {
    }

    public static void receive(CompoundTag sent, Component news) {
        sets = sent;
        TechniqueSetsScreen.answered(news);
    }

    static boolean known() {
        return sets != null;
    }

    static List<String> names() {
        return sets == null ? List.of() : TechniqueSetMath.names(sets);
    }

    static String[] slots(String name) {
        return sets == null ? null : TechniqueSetMath.slots(sets, name);
    }

    static String inSlots() {
        StatsData data = stats();
        if (sets == null || data == null) return null;
        return TechniqueSetMath.inSlots(sets, data.getTechniques().getEquippedSlots());
    }

    static StatsData stats() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player == null ? null : StatsProvider.get(StatsCapability.INSTANCE, mc.player).orElse(null);
    }

    static void send(TechniqueSets.Action action, String name, String to) {
        if (reachable()) ZeroNetwork.CHANNEL.sendToServer(new TechniqueSetC2S(action, name, to));
    }

    static boolean reachable() {
        Minecraft mc = Minecraft.getInstance();
        return mc.getConnection() != null && ZeroNetwork.CHANNEL.isRemotePresent(mc.getConnection().getConnection());
    }

    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        sets = null;
    }
}
