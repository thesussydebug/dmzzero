package com.dmzzero.charge;

import com.dmzzero.ZeroConfig;
import com.dragonminez.common.stats.techniques.Techniques;

import java.util.Arrays;

public final class LoadoutCharge {
    private static Boolean testOn;

    private LoadoutCharge() {
    }

    public static void setTestOn(Boolean on) {
        testOn = on;
    }

    private static boolean on() {
        return testOn != null ? testOn : ZeroConfig.SERVER.shrinkEndsCharge.get();
    }

    public static void handBack(Techniques t) {
        if (!t.isFormLoadoutActive() || !on()) return;
        String id = t.getChargingTechniqueId();
        if (id == null || id.isEmpty()) return;
        if (Arrays.asList(t.getEquippedSlots()).subList(0, Techniques.FORM_LOADOUT_SIZE).contains(id)) t.clearTechniqueCharge();
    }
}
