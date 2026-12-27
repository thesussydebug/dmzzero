package com.dmzzero.compat;

import com.dmzzero.DMZZero;
import net.minecraftforge.fml.ModList;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

public final class OverhaulClash {
    private static Method config;
    private static Field weighsStats;
    private static boolean looked;

    private OverhaulClash() {
    }

    public static boolean present() {
        return ModList.get().isLoaded("dmzrevamp");
    }

    public static boolean weighsStats() {
        look();
        if (weighsStats == null) return false;
        try {
            return weighsStats.getBoolean(config.invoke(null));
        } catch (ReflectiveOperationException e) {
            DMZZero.LOG.warn("Reading Overhaul's clash settings failed; combined attacks push like one attack", e);
            weighsStats = null;
            return false;
        }
    }

    private static void look() {
        if (looked) return;
        looked = true;
        if (!present()) return;
        try {
            config = Class.forName("com.dmzrevamp.config.KiClashConfigured").getMethod("get");
            weighsStats = config.getReturnType().getField("KiDMGInfluence");
        } catch (ReflectiveOperationException e) {
            DMZZero.LOG.warn("Overhaul's clash settings not found; combined attacks push like one attack", e);
        }
    }
}
