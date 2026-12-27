package com.dmzzero.client;

import com.dmzzero.DMZZero;
import com.dmzzero.ZeroConfig;
import com.dmzzero.beam.BeamMath;
import com.dmzzero.beam.BeamMath.V;
import com.dmzzero.mixin.client.SoundVolumeAccess;
import com.dmzzero.sound.KiVolume;
import com.dragonminez.common.init.entities.ki.AbstractKiProjectile;
import com.dragonminez.common.stats.StatsCapability;
import com.dragonminez.common.stats.StatsProvider;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.sound.PlaySoundEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Comparator;

@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID, value = Dist.CLIENT)
public final class OthersKi {
    private static final double REACH = 4;
    private static final double STRIKE_REACH = 8;
    private static final double OWN_LEAD = 1;

    private OthersKi() {
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onPlaySound(PlaySoundEvent event) {
        SoundInstance sound = event.getSound();
        if (!KiVolume.isKi(event.getName()) || !(sound instanceof SoundVolumeAccess access)) return;
        double share = ZeroConfig.CLIENT.othersKi.get();
        Minecraft mc = Minecraft.getInstance();
        if (share >= 1 || mc.level == null || mc.player == null) return;
        Vec3 at = new Vec3(sound.getX(), sound.getY(), sound.getZ());
        if (!(source(mc, at, KiVolume.isImpact(event.getName())) instanceof Player other) || own(mc, other)) return;
        double distance = mc.gameRenderer.getMainCamera().getPosition().distanceTo(at);
        access.dmzzero$setVolume(KiVolume.quieter(access.dmzzero$volume(), share, mc.options.getSoundSourceVolume(sound.getSource()), distance));
    }

    private static Entity source(Minecraft mc, Vec3 at, boolean impact) {
        for (Player player : mc.level.players()) {
            if (player.position().equals(at)) return player;
        }
        AbstractKiProjectile ki = nearestKi(mc, at);
        if (ki != null) return ki.getOwner();
        if (impact && mc.player.position().closerThan(at, STRIKE_REACH)) return mc.player;
        return nearestFighter(mc, at);
    }

    private static AbstractKiProjectile nearestKi(Minecraft mc, Vec3 at) {
        AbstractKiProjectile nearest = null;
        double closest = REACH;
        for (Entity entity : mc.level.entitiesForRendering()) {
            if (!(entity instanceof AbstractKiProjectile ki)) continue;
            double gap = gap(ki, at) - (own(mc, ki.getOwner()) ? OWN_LEAD : 0);
            if (gap >= closest) continue;
            closest = gap;
            nearest = ki;
        }
        return nearest;
    }

    private static double gap(AbstractKiProjectile ki, Vec3 at) {
        V along = BeamMath.direction(ki.getClashPitch(), ki.getClashYaw());
        return BeamMath.gap(new V(ki.getX(), ki.getY(), ki.getZ()), along, ki.getClashBeamLength(), new V(at.x, at.y, at.z));
    }

    private static LivingEntity nearestFighter(Minecraft mc, Vec3 at) {
        return mc.level.getEntitiesOfClass(LivingEntity.class, AABB.ofSize(at, REACH * 2, REACH * 2, REACH * 2)).stream()
                .min(Comparator.comparingDouble(fighter -> fighter.getBoundingBox().distanceToSqr(at))).orElse(null);
    }

    private static boolean own(Minecraft mc, Entity fighter) {
        if (fighter == null) return false;
        if (fighter == mc.player) return true;
        return StatsProvider.get(StatsCapability.INSTANCE, mc.player)
                .map(stats -> fighter.getUUID().equals(stats.getStatus().getFusionPartnerUUID())).orElse(false);
    }
}
