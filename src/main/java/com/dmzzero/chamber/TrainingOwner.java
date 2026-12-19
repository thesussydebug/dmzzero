package com.dmzzero.chamber;

import java.util.Locale;

public enum TrainingOwner {
    ULTRA("DMZ Ultra's"),
    ZERO("DMZ Zero's");

    private final String english;

    TrainingOwner(String english) {
        this.english = english;
    }

    public String english() {
        return english;
    }

    public String key() {
        return "dmzzero.settings.trainingOwner." + name().toLowerCase(Locale.ROOT);
    }
}
