package com.dmzzero.music;

import java.util.function.IntUnaryOperator;

public enum FightTrack {
    RANDOM(0),
    BULMA_IS_HAPPY(1),
    AWAY_ON_THE_BIKE(2),
    GOKUS_DINNER_BIRD(3),
    GOKU_LEAVES_WITH_UMIGAME(4),
    THE_JOYS_OF_TRAVEL(5),
    KAME_SENNIN_PREPARES_THE_KAMEHAMEHA(6),
    KURIRIN_ARRIVES_BY_BOAT(7),
    MILK_DELIVERY(8),
    CLIMBING_THE_TOWER(9),
    YAJIROBE_IN_ACTION(10),
    PROLOGUE_AND_SUBTITLE(11),
    CHA_LA_HEAD_CHA_LA(12),
    BRIDGE_COLLECTION(13),
    GOHANS_THEME(14),
    THE_DAYS_OF_TRAINING(15),
    PLANET_NAMEK_AND_HOPE_VANISH(16),
    DRAGON_BALL_Z(17),
    THE_STRONGEST_IN_THIS_WORLD(18),
    ONE_MORE_CONCLUSION(19),
    SON_GOKU_THE_SUPER_SAIYAJIN(20),
    GOODBYE_WARRIORS(21),
    ANGEL(22),
    ENTER_A_NEW_HERO(23),
    SON_GOKU_IS_THE_STRONGEST(24),
    THE_SUPER_WARRIOR_CANT_REST(25),
    BEERUS_TEA_TIME(26),
    UNDER_THE_BLUE_SKY(27),
    PLEASANT_DAYS(28),
    LIMIT_BREAK_X_SURVIVOR(29),
    LIKE_THAT_CLOUD(30),
    CALL_FOR_A_MIRACLE(31),
    FATHER_SON_VICTORY(32),
    VEGETAS_SACRIFICE(33),
    DEARLY_BELOVED(34),
    IN_THE_POOL(35),
    SAD_BROTHERS(36),
    WE_WILL_FINISH_THIS_GAME(37),
    STYX_HELIX(38),
    STAY_ALIVE_REGAIN(39);

    private static final int LAST_DRAGON_BALL_DISC = 33;
    private final int number;

    FightTrack(int number) {
        this.number = number;
    }

    public FightTrack pick(IntUnaryOperator below) {
        return this == RANDOM ? values()[1 + below.applyAsInt(LAST_DRAGON_BALL_DISC)] : this;
    }

    public String sound() {
        return "menu_music_" + number;
    }

    public String discKey() {
        return "item.dragonminez.music_disc_menu_music_" + number;
    }

    public static String withoutLead(String name) {
        int dash = name.indexOf(" - ");
        String rest = dash < 0 ? "" : name.substring(dash + 3).trim();
        return rest.isEmpty() ? name : rest;
    }

    public static String title(String discName) {
        return withoutLead(withoutLead(discName));
    }
}
