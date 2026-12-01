package com.dmzzero.technique;

import com.dragonminez.common.stats.techniques.KiAttackData;
import com.dragonminez.common.stats.techniques.StrikeAttackData;
import com.dragonminez.common.stats.techniques.TechniqueData;
import net.minecraft.network.chat.Component;

import java.util.Locale;

// dmz's own names for the kinds of technique
public final class TechniqueKinds {
    private TechniqueKinds() {
    }

    public static Component name(TechniqueData technique) {
        if (technique instanceof StrikeAttackData) return Component.translatableWithFallback("technique.type.strike", "Strike");
        KiAttackData.KiType kind = ((KiAttackData) technique).getKiType();
        if (kind == null) return Component.empty();
        String name = kind.name().toLowerCase(Locale.ROOT);
        return Component.translatableWithFallback("technique.type." + name, name.replace('_', ' '));
    }
}
