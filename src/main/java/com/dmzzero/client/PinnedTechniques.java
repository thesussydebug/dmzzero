package com.dmzzero.client;

import com.dmzzero.ZeroConfig;
import com.dmzzero.settings.LineFile;
import com.dmzzero.technique.PinOrder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.UnaryOperator;

public final class PinnedTechniques {
    private static final String FILE = "dmzzero/pinned-techniques.txt";
    private static final String STAR = "★ ";

    private static Set<String> pins;
    private static boolean hintChecked;
    private static boolean naming;

    private PinnedTechniques() {
    }

    public static void order(List<String> entries) {
        if (!on() || !PinOrder.techniqueList(entries)) return;
        showHintOnce();
        PinOrder.pinnedFirst(entries, pins());
    }

    public static Object clicked(List<?> entries, Object entry) {
        if (entry instanceof String id && on() && Screen.hasShiftDown() && PinOrder.techniqueList(entries) && PinOrder.pinnable(id)) {
            toggle(id);
        }
        return entry;
    }

    public static String shownName(String entry, UnaryOperator<String> menuName) {
        if (naming || !on() || !pins().contains(entry)) return null;
        naming = true;
        try {
            return STAR + menuName.apply(entry);
        } finally {
            naming = false;
        }
    }

    public static void toggle(String id) {
        Set<String> set = pins();
        if (!set.remove(id)) set.add(id);
        save();
    }

    private static boolean on() {
        return ZeroConfig.CLIENT.pinTechniques.get();
    }

    private static Set<String> pins() {
        if (pins == null) pins = load();
        return pins;
    }

    private static Set<String> load() {
        Set<String> out = new LinkedHashSet<>();
        for (String line : LineFile.read(FILE)) {
            String id = line.trim();
            if (PinOrder.pinnable(id)) out.add(id);
        }
        return out;
    }

    private static void save() {
        LineFile.write(FILE, pins());
    }

    private static void showHintOnce() {
        if (hintChecked) return;
        hintChecked = true;
        if (LineFile.exists(FILE)) return;
        save();
        Minecraft mc = Minecraft.getInstance();
        mc.getToasts().addToast(SystemToast.multiline(mc, SystemToast.SystemToastIds.TUTORIAL_HINT,
                Component.translatableWithFallback("toast.dmzzero.pins.title", "Pin techniques"),
                Component.translatableWithFallback("toast.dmzzero.pins.text", "Shift-click a technique to keep it at the top of this list.")));
    }
}
