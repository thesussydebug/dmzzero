package com.dmzzero.sound;

import java.util.Set;

public enum KiSound {
    TRANSFORM("transform", "transform", "transforming is", "transform_on", "insta_form_on", "aura_start"),
    DETRANSFORM("detransform", "detransform", "leaving a form is", "transform_off"),
    OUT_OF_KI("no_ki_detransform", "outOfKi", "losing a form to empty ki is", "no_ki_form"),
    KI_BLAST("ki_blast", "kiBlast", "ki blasts are", "kiblast_shoot");

    private final String id;
    private final String key;
    private final String what;
    private final Set<String> dmzSounds;

    KiSound(String id, String key, String what, String... dmzSounds) {
        this.id = id;
        this.key = key;
        this.what = what;
        this.dmzSounds = Set.of(dmzSounds);
    }

    public String id() {
        return id;
    }

    public String key() {
        return key;
    }

    public String comment() {
        return "How loud " + what + ". 0 plays DragonMineZ's own sound.";
    }

    public static KiSound inPlaceOf(String dmzSound) {
        for (KiSound sound : values()) {
            if (sound.dmzSounds.contains(dmzSound)) return sound;
        }
        return null;
    }
}
