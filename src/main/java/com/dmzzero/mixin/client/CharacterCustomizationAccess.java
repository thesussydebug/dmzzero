package com.dmzzero.mixin.client;

import com.dragonminez.client.gui.character.CharacterCustomizationScreen;
import com.dragonminez.common.stats.character.Character;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value = CharacterCustomizationScreen.class, remap = false)
public interface CharacterCustomizationAccess {
    @Accessor("character")
    Character dmzzero$character();
}
