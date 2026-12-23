package com.dmzzero.twin;

import com.dragonminez.common.stats.techniques.KiAttackData;
import com.dragonminez.common.stats.techniques.KiAttackData.KiType;
import com.dragonminez.common.stats.techniques.TechniqueData;

import java.util.EnumSet;
import java.util.Set;

public final class TwinRules {
    private static final Set<KiType> CHARGED = EnumSet.of(KiType.MEDIUM_BALL, KiType.GIANT_BALL, KiType.WAVE, KiType.BEAM, KiType.DISK);
    private static final Set<KiType> INSTANT = EnumSet.of(KiType.SMALL_BALL, KiType.LASER);
    private static final Set<String> KNOWN_BY_ID = Set.of("heat_dome", "soul_punisher", "neo_kikoho", "kill_driver");

    private TwinRules() {
    }

    public static boolean joins(TechniqueData technique) {
        return technique instanceof KiAttackData attack && (CHARGED.contains(attack.getKiType()) || INSTANT.contains(attack.getKiType()))
                && attack.getEffectiveUtility() == KiAttackData.Utility.DAMAGE && attack.getDamageMultiplier() > 0;
    }

    public static boolean carries(TechniqueData technique) {
        return joins(technique) && CHARGED.contains(((KiAttackData) technique).getKiType());
    }

    public static boolean shapes(TechniqueData technique) {
        return carries(technique) && !KNOWN_BY_ID.contains(technique.getId());
    }

    public static double power(KiAttackData attack) {
        return (double) attack.getDamageMultiplier() * attack.getConfiguredDamageMultiplier() * attack.getOutputMultiplier();
    }

    public static int price(KiAttackData attack) {
        KiAttackData priced = copy(attack);
        priced.calculateDerivedValues();
        return Math.max(0, Math.round(priced.getTpCost()));
    }

    public static KiAttackData copy(KiAttackData attack) {
        KiAttackData copy = new KiAttackData();
        copy.load(attack.save());
        return copy;
    }
}
