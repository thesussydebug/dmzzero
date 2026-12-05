package com.dmzzero.client;

import com.dragonminez.common.stats.StatsData;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;

public final class SkillsMenuEntries {
    private record Entry(String id, Supplier<Component> title, BooleanSupplier listed, UnaryOperator<Screen> screen) {
    }

    private static final List<Entry> ENTRIES = List.of(
            new Entry("__dmzzero_ki_blast__", KiBlastScreen::title, SkillsMenuEntries::kiBlastListed, KiBlastScreen::new),
            new Entry("__dmzzero_technique_sets__", TechniqueSetsScreen::title, TechniqueSetsScreen::inMenu, TechniqueSetsScreen::new));

    private SkillsMenuEntries() {
    }

    private static boolean kiBlastListed() {
        StatsData stats = KiBlastKeys.stats();
        return KiBlastKeys.on() && stats != null && stats.getSkills().hasSkill("kicontrol");
    }

    public static boolean add(List<Object> entries, Object newSkill) {
        for (Entry entry : ENTRIES) if (entry.listed().getAsBoolean()) entries.add(entry.id());
        return entries.add(newSkill);
    }

    public static void place(List<String> entries) {
        int at = 1;
        for (Entry entry : ENTRIES) {
            if (entries.remove(entry.id())) entries.add(Math.min(at++, entries.size()), entry.id());
        }
    }

    public static String name(String id) {
        Entry entry = find(id);
        return entry == null ? null : entry.title().get().getString();
    }

    public static Object pick(Object id) {
        Entry entry = find(id);
        if (entry == null) return id;
        Minecraft mc = Minecraft.getInstance();
        Screen menu = mc.screen;
        mc.tell(() -> {
            if (mc.screen == menu) mc.setScreen(entry.screen().apply(menu));
        });
        return null;
    }

    private static Entry find(Object id) {
        for (Entry entry : ENTRIES) if (entry.id().equals(id)) return entry;
        return null;
    }
}
