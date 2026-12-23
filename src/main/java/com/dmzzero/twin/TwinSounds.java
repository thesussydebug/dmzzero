package com.dmzzero.twin;

import com.dragonminez.common.init.MainSounds;
import net.minecraft.sounds.SoundEvent;

final class TwinSounds {
    private static final String KAMEHAMEHA = "kamehameha";
    private static final String FINAL_FLASH = "final_flash";

    private TwinSounds() {
    }

    static SoundEvent charge(String techniqueId) {
        return switch (techniqueId) {
            case KAMEHAMEHA -> MainSounds.KI_KAME_CHARGE.get();
            case FINAL_FLASH -> MainSounds.KI_FINALFLASH_CHARGE.get();
            default -> MainSounds.KI_EXPLOSION_CHARGE.get();
        };
    }

    static SoundEvent fire(String techniqueId) {
        return FINAL_FLASH.equals(techniqueId) ? MainSounds.KI_FINALFLASH_FIRE.get() : MainSounds.KI_KAME_FIRE.get();
    }
}
