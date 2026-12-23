package com.dmzzero.compat;

import java.util.Locale;

public enum UltraKeys {
    MOVE("Move off K"),
    MOVED("Moved off K"),
    LEAVE("Leave alone");

    private final String english;

    UltraKeys(String english) {
        this.english = english;
    }

    public String english() {
        return english;
    }

    public String key() {
        return "dmzzero.settings.ultraKeys." + name().toLowerCase(Locale.ROOT);
    }
}
