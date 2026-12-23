package com.dmzzero.twin;

import com.dragonminez.common.stats.techniques.KiAttackData;

public final class ShapedAttack extends KiAttackData {
    private final String combinedId;

    ShapedAttack(KiAttackData combined, String shape) {
        combinedId = combined.getId();
        load(combined.save());
        setId(shape);
    }

    public String combinedId() {
        return combinedId;
    }
}
