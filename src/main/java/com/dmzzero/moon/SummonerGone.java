package com.dmzzero.moon;

import java.util.Locale;

public enum SummonerGone {
    STAYS("Stays until destroyed"),
    TIMER("Stays out its timer"),
    GOES("Goes with the summoner");

    private final String english;

    SummonerGone(String english) {
        this.english = english;
    }

    public String english() {
        return english;
    }

    public String key() {
        return "dmzzero.settings.summonerGone." + name().toLowerCase(Locale.ROOT);
    }
}
