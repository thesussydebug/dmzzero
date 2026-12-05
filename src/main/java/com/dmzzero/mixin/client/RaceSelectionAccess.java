package com.dmzzero.mixin.client;

import com.dragonminez.client.gui.character.RaceSelectionScreen;
import com.dragonminez.common.stats.character.Character;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value = RaceSelectionScreen.class, remap = false)
public interface RaceSelectionAccess {
    @Accessor("character")
    Character dmzzero$character();
}
