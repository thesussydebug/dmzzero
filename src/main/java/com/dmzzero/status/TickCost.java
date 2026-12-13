package com.dmzzero.status;

import com.dmzzero.DMZZero;
import com.dmzzero.ZeroConfig;
import net.minecraft.SharedConstants;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStartingEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntSupplier;

@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID)
public final class TickCost {
    private static final TickWindow WINDOW = new TickWindow();
    private static final List<List<IntSupplier>> HELD = new ArrayList<>();
    private static volatile Thread serverThread;
    private static volatile Boolean testTiming;
    private static volatile Integer testWindow;
    private static long tickStart;
    private static boolean timed;

    private TickCost() {
    }

    public static int id(String section, IntSupplier... held) {
        synchronized (HELD) {
            int id = WINDOW.id(section);
            while (HELD.size() <= id) HELD.add(new ArrayList<>());
            HELD.get(id).addAll(List.of(held));
            return id;
        }
    }

    public static long start() {
        if (Thread.currentThread() != serverThread || !timing()) return 0;
        return System.nanoTime();
    }

    public static boolean timing() {
        Boolean test = testTiming;
        return test != null ? test : ZeroConfig.SERVER.statusTiming.get();
    }

    public static void setTestTiming(Boolean on) {
        testTiming = on;
    }

    public static void setTestWindow(Integer ticks) {
        testWindow = ticks;
        WINDOW.clear();
    }

    public static void add(int id, long start) {
        if (start != 0) WINDOW.add(id, System.nanoTime() - start);
    }

    public static TickWindow.Report report() {
        return WINDOW.report();
    }

    public static int held(String section) {
        synchronized (HELD) {
            int id = WINDOW.id(section);
            return id < HELD.size() && !HELD.get(id).isEmpty() ? sum(HELD.get(id)) : -1;
        }
    }

    public static Map<String, Integer> held() {
        synchronized (HELD) {
            List<String> names = WINDOW.names();
            Map<String, Integer> out = new LinkedHashMap<>();
            for (int id = 0; id < HELD.size() && id < names.size(); id++) {
                if (!HELD.get(id).isEmpty()) out.put(names.get(id), sum(HELD.get(id)));
            }
            return out;
        }
    }

    private static int sum(List<IntSupplier> counts) {
        int sum = 0;
        for (IntSupplier s : counts) sum += s.getAsInt();
        return sum;
    }

    @SubscribeEvent
    public static void onServerStarting(ServerStartingEvent event) {
        serverThread = Thread.currentThread();
        WINDOW.clear();
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onTickStart(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.START) return;
        tickStart = start();
        if (tickStart != 0 && !timed) WINDOW.clear();
        timed = tickStart != 0;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || tickStart == 0) return;
        WINDOW.whole(System.nanoTime() - tickStart);
        tickStart = 0;
        Integer test = testWindow;
        WINDOW.endTick(test != null ? test : ZeroConfig.SERVER.statusSeconds.get() * SharedConstants.TICKS_PER_SECOND);
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        serverThread = null;
        timed = false;
        tickStart = 0;
        testTiming = null;
        testWindow = null;
        WINDOW.clear();
    }
}
