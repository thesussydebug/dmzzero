package com.dmzzero.client;

import com.dmzzero.DMZZero;
import com.dmzzero.ZeroConfig;
import com.dmzzero.sound.KiBall;
import com.dmzzero.sound.KiSound;
import com.dragonminez.common.init.entities.ki.KiBlastEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.sound.PlaySoundEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Comparator;

@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID, value = Dist.CLIENT)
public final class KiSounds {
    private static final String DMZ = "dragonminez";
    private static final double BALL_RANGE = 4;

    private KiSounds() {
    }

    static ResourceLocation location(KiSound sound) {
        return new ResourceLocation(DMZZero.MOD_ID, "ki." + sound.id());
    }

    private static float volume(KiSound sound) {
        return ZeroConfig.CLIENT.kiSoundVolumes.get(sound).get().floatValue();
    }

    private static boolean on(KiSound sound) {
        return sound != null && ZeroConfig.CLIENT.kiSounds.get() && volume(sound) > 0;
    }

    @SubscribeEvent
    public static void onPlaySound(PlaySoundEvent event) {
        SoundInstance dmz = event.getSound();
        if (dmz == null || !dmz.getLocation().getNamespace().equals(DMZ)) return;
        KiSound ours = KiSound.inPlaceOf(dmz.getLocation().getPath());
        if (!on(ours) || ours == KiSound.KI_BLAST && ballKeepsDmzSound(dmz)) return;
        event.setSound(inPlaceOf(dmz, ours, Minecraft.getInstance().getSoundManager()));
    }

    private static boolean ballKeepsDmzSound(SoundInstance dmz) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return false;
        Vec3 at = new Vec3(dmz.getX(), dmz.getY(), dmz.getZ());
        return mc.level.getEntitiesOfClass(KiBlastEntity.class, AABB.ofSize(at, BALL_RANGE * 2, BALL_RANGE * 2, BALL_RANGE * 2)).stream()
                .min(Comparator.comparingDouble(ball -> ball.position().distanceToSqr(at)))
                .filter(ball -> KiBall.keepsDmzSound(ball.getKiRenderType())).isPresent();
    }

    private static SoundInstance inPlaceOf(SoundInstance dmz, KiSound ours, SoundManager manager) {
        dmz.resolve(manager);
        return new SimpleSoundInstance(location(ours), dmz.getSource(), dmz.getVolume() * volume(ours), dmz.getPitch(),
                SoundInstance.createUnseededRandom(), false, 0, dmz.getAttenuation(), dmz.getX(), dmz.getY(), dmz.getZ(), dmz.isRelative());
    }
}
