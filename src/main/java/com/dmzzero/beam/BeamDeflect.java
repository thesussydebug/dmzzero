package com.dmzzero.beam;

import com.dmzzero.DMZZero;
import com.dmzzero.ZeroConfig;
import com.dmzzero.beam.BeamMath.V;
import com.dmzzero.mixin.KiWaveAccess;
import com.dragonminez.common.combat.logic.player.TargetHelper;
import com.dragonminez.common.init.entities.ki.KiWaveEntity;
import com.dragonminez.common.stats.StatsCapability;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.stats.StatsProvider;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID)
public final class BeamDeflect {
    private static final double DEFLECT_HEIGHT_SHARE = 0.6;
    private static final float RESTARTED_BEAM_LENGTH = 1.0f;
    private static final Map<Integer, UUID> DEFLECTED = new HashMap<>();
    private static int deflected;

    private BeamDeflect() {
    }

    public static boolean blocks(KiWaveEntity wave, LivingEntity target) {
        if (wave.level().isClientSide() || !(target instanceof ServerPlayer defender)) return false;
        UUID deflectedBy = DEFLECTED.get(wave.getId());
        if (deflectedBy != null) return deflectedBy.equals(defender.getUUID());
        if (!canDeflect(wave, defender)) return false;
        deflect(wave, defender);
        return true;
    }

    public static boolean canDeflect(KiWaveEntity wave, ServerPlayer defender) {
        if (!ZeroConfig.SERVER.beamDeflect.get() || !defender.isAlive() || wave.isClashLocked()) return false;
        Entity owner = wave.getOwner();
        if (owner == defender) return false;
        StatsData d = stats(defender);
        if (d == null || !d.getStatus().isBlocking() || d.getStatus().isKnockedDown() || d.getStatus().isStunned()) return false;
        if (!facesTheBeam(wave, defender)) return false;
        return outpowers(wave, defender, d, ZeroConfig.SERVER.deflectRatio.get());
    }

    public static boolean canTurnAside(KiWaveEntity wave, ServerPlayer player, double ratio) {
        if (!player.isAlive() || wave.isRemoved() || !wave.isFiring() || wave.isClashLocked() || wasDeflected(wave)) return false;
        Entity owner = wave.getOwner();
        if (owner == player || owner instanceof Player p && TargetHelper.areFriendlyPlayers(player, p)) return false;
        StatsData d = stats(player);
        return d != null && outpowers(wave, player, d, ratio);
    }

    private static boolean outpowers(KiWaveEntity wave, ServerPlayer defender, StatsData d, double ratio) {
        StatsData o = wave.getOwner() instanceof Player p ? stats(p) : null;
        if (o != null && o.getStatus().isHasCreatedCharacter()) return DeflectMath.strongerBy(d.getBattlePower(), o.getBattlePower(), ratio);
        return DeflectMath.weakHit(wave.getDamagePerHit(), defender.getMaxHealth(), ZeroConfig.SERVER.deflectShare.get());
    }

    private static boolean facesTheBeam(KiWaveEntity wave, ServerPlayer defender) {
        Vec3 look = defender.getLookAngle();
        Vec3 dir = Vec3.directionFromRotation(wave.getXRot(), wave.getYRot());
        return DeflectMath.facing(new V(look.x, look.y, look.z), new V(dir.x, dir.y, dir.z), ZeroConfig.SERVER.deflectAngle.get());
    }

    private static StatsData stats(Player p) {
        return StatsProvider.get(StatsCapability.INSTANCE, p).orElse(null);
    }

    public static void deflect(KiWaveEntity wave, ServerPlayer defender) {
        float yaw = wave.getYRot();
        float pitch = DeflectMath.deflectedPitch(wave.getXRot());
        wave.setContinuousFollow(false);
        Vec3 at = defender.position().add(0, defender.getBbHeight() * DEFLECT_HEIGHT_SHARE, 0);
        wave.setPos(at.x, at.y, at.z);
        wave.setYRot(yaw);
        wave.setXRot(pitch);
        wave.getEntityData().set(KiWaveAccess.dmzzero$fixedYaw(), yaw);
        wave.getEntityData().set(KiWaveAccess.dmzzero$fixedPitch(), pitch);
        wave.setBeamLength(RESTARTED_BEAM_LENGTH);
        DEFLECTED.put(wave.getId(), defender.getUUID());
        showDeflection(defender.serverLevel(), at);
        deflected++;
    }

    private static void showDeflection(ServerLevel level, Vec3 at) {
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, at.x, at.y, at.z, 24, 0.4, 0.4, 0.4, 0.4);
        level.sendParticles(ParticleTypes.CRIT, at.x, at.y, at.z, 16, 0.3, 0.3, 0.3, 0.6);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.PLAYER_ATTACK_KNOCKBACK, SoundSource.PLAYERS, 1.0f, 0.6f);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 0.4f, 1.6f);
    }

    @SubscribeEvent
    public static void onLeave(EntityLeaveLevelEvent event) {
        if (!event.getLevel().isClientSide() && event.getEntity() instanceof KiWaveEntity) DEFLECTED.remove(event.getEntity().getId());
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        DEFLECTED.clear();
    }

    public static boolean wasDeflected(KiWaveEntity wave) {
        return DEFLECTED.containsKey(wave.getId());
    }

    public static int deflected() {
        return deflected;
    }
}
