package com.dmzzero.swat;

import com.dmzzero.DMZZero;
import com.dmzzero.ZeroConfig;
import com.dmzzero.beam.BeamMath.V;
import com.dmzzero.mixin.ShulkerBulletAccess;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.AbstractHurtingProjectile;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ShulkerBullet;
import net.minecraft.world.entity.projectile.SmallFireball;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.level.ExplosionEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;

@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID)
public final class Fireballs {
    public static final TagKey<EntityType<?>> SWATTABLE = TagKey.create(Registries.ENTITY_TYPE, new ResourceLocation(DMZZero.MOD_ID, "swattable"));
    private static final String SWATTED = "dmzzeroSwatted";
    private static final double PULL = 0.1;

    private Fireballs() {
    }

    static boolean swat(ServerLevel level, ServerPlayer p, V eye, V look, double reach) {
        if (!ZeroConfig.SERVER.swatFireballs.get()) return false;
        Projectile shot = nearest(level, p, eye, look, reach);
        if (shot == null) return false;
        V speed = SwatMath.velocity(look, shot.getDeltaMovement().length(), Swats.MIN_SPEED, ZeroConfig.SERVER.swatBoost.get());
        if (speed == null) return false;
        shot.setOwner(p);
        shot.getPersistentData().putBoolean(SWATTED, true);
        shot.setDeltaMovement(speed.x(), speed.y(), speed.z());
        shot.hasImpulse = true;
        shot.hurtMarked = true;
        if (shot instanceof ShulkerBullet) {
            ((ShulkerBulletAccess) shot).dmzzero$setFinalTarget(null);
            ((ShulkerBulletAccess) shot).dmzzero$setTargetId(null);
        }
        if (shot instanceof AbstractHurtingProjectile fireball) turn(level, fireball, speed.scale(PULL / speed.length()));
        Swats.impact(level, shot.position().add(0, shot.getBbHeight() * 0.5, 0));
        return true;
    }

    private static Projectile nearest(ServerLevel level, ServerPlayer p, V eye, V look, double reach) {
        Vec3 e = new Vec3(eye.x(), eye.y(), eye.z());
        List<Projectile> shots = level.getEntitiesOfClass(Projectile.class, new AABB(e, e).inflate(reach + 1),
                s -> s.getType().is(SWATTABLE) && !s.isRemoved() && s.getOwner() != p);
        Projectile best = null;
        double bestD = Double.MAX_VALUE;
        for (Projectile s : shots) {
            V at = new V(s.getX(), s.getY() + s.getBbHeight() * 0.5, s.getZ());
            Vec3 m = s.getDeltaMovement();
            if (!SwatMath.inWindow(eye, look, at, new V(m.x, m.y, m.z), reach, Swats.CONE_DEG)) continue;
            double d = at.sub(eye).length();
            if (d < bestD) {
                best = s;
                bestD = d;
            }
        }
        return best;
    }

    private static void turn(ServerLevel level, AbstractHurtingProjectile fireball, V pull) {
        fireball.xPower = pull.x();
        fireball.yPower = pull.y();
        fireball.zPower = pull.z();
        ServerChunkCache chunks = level.getChunkSource();
        chunks.broadcast(fireball, fireball.getAddEntityPacket());
        List<SynchedEntityData.DataValue<?>> data = fireball.getEntityData().getNonDefaultValues();
        if (data != null) chunks.broadcast(fireball, new ClientboundSetEntityDataPacket(fireball.getId(), data));
        chunks.broadcast(fireball, new ClientboundSetEntityMotionPacket(fireball));
    }

    public static boolean swatted(Entity shot) {
        return shot != null && shot.getPersistentData().getBoolean(SWATTED);
    }

    @SubscribeEvent
    public static void onAttack(AttackEntityEvent event) {
        if (!(event.getTarget() instanceof Projectile shot) || !shot.getType().is(SWATTABLE) || !(event.getEntity() instanceof ServerPlayer p)) return;
        if (!swatted(shot)) Swats.swing(p, InteractionHand.MAIN_HAND);
        if (swatted(shot) && shot.getOwner() == p) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onImpact(ProjectileImpactEvent event) {
        Projectile shot = event.getProjectile();
        if (!(shot.level() instanceof ServerLevel level) || !swatted(shot)) return;
        HitResult hit = event.getRayTraceResult();
        if (hit instanceof EntityHitResult e && e.getEntity() == shot.getOwner()) {
            event.setImpactResult(ProjectileImpactEvent.ImpactResult.SKIP_ENTITY);
        } else if (hit instanceof BlockHitResult && shot instanceof SmallFireball) {
            event.setImpactResult(ProjectileImpactEvent.ImpactResult.STOP_AT_CURRENT_NO_DAMAGE);
            level.sendParticles(ParticleTypes.SMOKE, shot.getX(), shot.getY(), shot.getZ(), 6, 0.1, 0.1, 0.1, 0.02);
            shot.discard();
        }
    }

    @SubscribeEvent
    public static void onExplosion(ExplosionEvent.Detonate event) {
        if (swatted(event.getExplosion().getDirectSourceEntity())) event.getAffectedBlocks().clear();
    }
}
