package com.dmzzero.technique;

import com.dmzzero.DMZZero;
import com.dragonminez.common.stats.techniques.Techniques;
import net.minecraftforge.fml.ModList;

import java.lang.reflect.Method;

final class OverhaulEquipRules {
    private static Method rule;
    private static boolean looked;

    private OverhaulEquipRules() {
    }

    static boolean blocks(Techniques techniques, int slot, String id) {
        Method m = rule();
        if (m == null) return false;
        try {
            return m.invoke(null, techniques, slot, id) != null;
        } catch (ReflectiveOperationException e) {
            DMZZero.LOG.warn("Overhaul's technique equip rule failed", e);
            return false;
        }
    }

    private static Method rule() {
        if (looked) return rule;
        looked = true;
        if (!ModList.get().isLoaded("dmzrevamp")) return null;
        try {
            rule = Class.forName("com.dmzrevamp.revamp.ki.KiAttackEquipRules")
                    .getMethod("blockedCategory", Techniques.class, int.class, String.class);
        } catch (ReflectiveOperationException e) {
            DMZZero.LOG.warn("Overhaul's technique equip rule not found; technique sets won't apply its limits", e);
        }
        return rule;
    }
}
