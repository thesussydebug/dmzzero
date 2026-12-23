package com.dmzzero.twin;

import com.dragonminez.common.stats.techniques.KiAttackData;

final class Joined {
    final KiAttackData attack;
    final boolean tapped;
    final int cooldown;
    float percent;
    float share;
    float owed;

    Joined(KiAttackData attack, boolean tapped, int cooldown) {
        this.attack = attack;
        this.tapped = tapped;
        this.cooldown = cooldown;
    }
}
