package com.dmzzero.mixin.client;

import net.minecraft.client.resources.sounds.AbstractSoundInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(AbstractSoundInstance.class)
public interface SoundVolumeAccess {
    @Accessor("volume")
    float dmzzero$volume();

    @Accessor("volume")
    void dmzzero$setVolume(float volume);
}
