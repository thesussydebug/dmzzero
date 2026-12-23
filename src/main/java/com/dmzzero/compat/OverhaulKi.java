package com.dmzzero.compat;

import com.dmzzero.DMZZero;
import com.dmzzero.twin.TwinMath;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.stats.techniques.KiAttackData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.fml.ModList;

import java.lang.reflect.Method;

public final class OverhaulKi {
    private static Method discount;
    private static boolean looked;

    private OverhaulKi() {
    }

    public static double price(ServerPlayer player, StatsData data, KiAttackData attack) {
        double full = attack.getCalculatedCost(data);
        Method m = discount();
        if (m == null) return full;
        try {
            return (Double) m.invoke(null, player, data, attack, full);
        } catch (ReflectiveOperationException e) {
            DMZZero.LOG.warn("Overhaul's class ki discount failed; combined attacks and ki tosses use the normal price", e);
            discount = null;
            return full;
        }
    }

    public static float mostCharge() {
        return ModList.get().isLoaded("dmzrevamp") ? TwinMath.MOST : TwinMath.OVERCHARGED;
    }

    private static Method discount() {
        if (looked) return discount;
        looked = true;
        if (!ModList.get().isLoaded("dmzrevamp")) return null;
        try {
            discount = Class.forName("com.dmzrevamp.revamp.classes.skills.ClassSkillEvents")
                    .getMethod("adjustKiActionCost", ServerPlayer.class, StatsData.class, KiAttackData.class, double.class);
        } catch (ReflectiveOperationException e) {
            DMZZero.LOG.warn("Overhaul's class ki discount not found; combined attacks and ki tosses use the normal price", e);
        }
        return discount;
    }
}
