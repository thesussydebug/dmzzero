package com.dmzzero.moon;

import com.dmzzero.ZeroConfig;
import com.dragonminez.common.config.FormConfig;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.stats.extras.ActionMode;
import com.dragonminez.common.util.TransformationsHelper;
import net.minecraft.world.entity.player.Player;

public final class GoldenOozaru {
    static final String GOLDEN = "goldenoozaru";
    private static int refused;

    private GoldenOozaru() {
    }

    public static boolean gated(FormConfig.FormData form) {
        return golden(form) && ZeroConfig.SERVER.moonGoldenNeedsMoon.get();
    }

    static boolean golden(FormConfig.FormData form) {
        return form != null && GOLDEN.equalsIgnoreCase(form.getName());
    }

    public static boolean autoCharges(Player player, StatsData data, boolean lookingAtFakeMoon) {
        if (player == null || data == null) return false;
        if (data.getStatus().getSelectedAction() != ActionMode.FORM || data.getCharacter().hasActiveStackForm()) return false;
        if (!golden(TransformationsHelper.getNextAvailableForm(data))) return false;
        boolean starts = fromOozaru(data) ? ZeroConfig.read(ZeroConfig.SERVER.moonGoldenByMoon, false)
                : !data.getCharacter().hasActiveForm() && ZeroConfig.read(ZeroConfig.SERVER.moonGoldenNeedsMoon, false);
        return starts && (MoonLook.byMoon(player) || lookingAtFakeMoon);
    }

    static boolean fromOozaru(StatsData data) {
        return TransformationsHelper.isOozaruForm(data.getCharacter().getActiveFormData());
    }

    public static boolean mayCharge(Player player, StatsData data) {
        if (!gated(TransformationsHelper.getNextAvailableForm(data))) return TransformationsHelper.shouldAutoChargeOozaru(player, data);
        if (fromOozaru(data) || TransformationsHelper.shouldAutoChargeOozaru(player, data)) return true;
        refused++;
        return false;
    }

    public static boolean refusesInstant(FormConfig.FormData form, StatsData data) {
        if (TransformationsHelper.isOozaruForm(form)) return true;
        if (!gated(form) || fromOozaru(data)) return false;
        refused++;
        return true;
    }

    public static int refusals() {
        return refused;
    }
}
