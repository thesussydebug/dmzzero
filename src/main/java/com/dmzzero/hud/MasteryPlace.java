package com.dmzzero.hud;

import java.util.Locale;

public enum MasteryPlace {
    BOTTOM_RIGHT("Bottom right"),
    BOTTOM_LEFT("Bottom left"),
    TOP_RIGHT("Top right"),
    TOP_LEFT("Top left"),
    ABOVE_HUNGER("Above hunger");

    private final String english;

    MasteryPlace(String english) {
        this.english = english;
    }

    public String english() {
        return english;
    }

    public String key() {
        return "dmzzero.settings.place." + name().toLowerCase(Locale.ROOT);
    }

    public boolean top() {
        return this == TOP_RIGHT || this == TOP_LEFT;
    }
}
