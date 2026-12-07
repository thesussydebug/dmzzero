package com.dmzzero.client;

import com.dmzzero.DMZZero;
import com.dmzzero.callout.BattleCryMath;
import com.dmzzero.network.BattleCryC2S;
import com.dmzzero.network.ZeroNetwork;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID, value = Dist.CLIENT)
public final class ClientBattleCries {
    private static final int SEND_EVERY = 40;
    private static final Map<String, String> CRIES = new HashMap<>();
    private static final Deque<List<BattleCryMath.Change>> UNSENT = new ArrayDeque<>();
    private static boolean known;
    private static int wait;

    private ClientBattleCries() {
    }

    public static void receive(Map<String, String> cries) {
        CRIES.clear();
        CRIES.putAll(cries);
        for (List<BattleCryMath.Change> changes : UNSENT) put(changes);
        known = true;
    }

    static boolean known() {
        return known;
    }

    static String cry(String techniqueId) {
        return CRIES.getOrDefault(techniqueId, "");
    }

    static void send(List<BattleCryMath.Change> changes) {
        if (changes.isEmpty() || !reachable()) return;
        put(changes);
        UNSENT.addAll(BattleCryMath.batches(changes));
    }

    private static void put(List<BattleCryMath.Change> changes) {
        for (BattleCryMath.Change c : changes) {
            if (c.cry().isEmpty()) CRIES.remove(c.id());
            else CRIES.put(c.id(), c.cry());
        }
    }

    static boolean reachable() {
        Minecraft mc = Minecraft.getInstance();
        return mc.getConnection() != null && ZeroNetwork.CHANNEL.isRemotePresent(mc.getConnection().getConnection());
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (wait > 0) wait--;
        if (wait > 0 || UNSENT.isEmpty()) return;
        List<BattleCryMath.Change> next = UNSENT.poll();
        if (reachable()) ZeroNetwork.CHANNEL.sendToServer(new BattleCryC2S(next));
        wait = SEND_EVERY;
    }

    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        CRIES.clear();
        UNSENT.clear();
        known = false;
        wait = 0;
    }
}
