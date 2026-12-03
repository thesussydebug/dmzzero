package com.dmzzero.compat.jei;

import java.util.List;

record SkillOffer(String skill, boolean technique, int cost, List<String> races) {
    static final int NO_COST = -1;

    boolean priced() {
        return cost != NO_COST;
    }

    boolean limited() {
        return !races.isEmpty();
    }
}
