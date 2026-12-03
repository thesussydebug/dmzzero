package com.dmzzero.client;

import com.dragonminez.common.stats.StatsData;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.List;

public final class KiBlastMenu {
    private static final String ENTRY = "__dmzzero_ki_blast__";

    private KiBlastMenu() {
    }

    static Component title() {
        return Component.translatableWithFallback("gui.dmzzero.blast.title", "Ki Blast");
    }

    public static boolean is(Object entry) {
        return ENTRY.equals(entry);
    }

    public static String name() {
        return title().getString();
    }

    public static boolean add(List<Object> entries, Object newSkill) {
        StatsData stats = KiBlastKeys.stats();
        if (KiBlastKeys.on() && stats != null && stats.getSkills().hasSkill("kicontrol")) entries.add(ENTRY);
        return entries.add(newSkill);
    }

    public static void place(List<String> entries) {
        if (entries.remove(ENTRY)) entries.add(Math.min(1, entries.size()), ENTRY);
    }

    public static Object pick(Object entry) {
        if (!is(entry)) return entry;
        Minecraft mc = Minecraft.getInstance();
        Screen menu = mc.screen;
        mc.tell(() -> {
            if (mc.screen == menu) mc.setScreen(new KiBlastScreen(menu));
        });
        return null;
    }
}
