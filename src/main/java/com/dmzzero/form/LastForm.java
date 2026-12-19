package com.dmzzero.form;

import com.dmzzero.DMZZero;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID)
public final class LastForm {
    static final String TAG = "dmzTransformMobEffects";

    private LastForm() {
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onClone(PlayerEvent.Clone event) {
        if (event.isWasDeath()) return;
        carry(event.getOriginal().getPersistentData(), event.getEntity().getPersistentData());
    }

    static void carry(CompoundTag was, CompoundTag now) {
        if (!was.contains(TAG, Tag.TAG_COMPOUND) || now.contains(TAG)) return;
        now.put(TAG, was.getCompound(TAG).copy());
    }
}
