package com.dmzzero.client;

import com.dmzzero.DMZZero;
import com.dmzzero.ZeroConfig;
import com.dmzzero.beam.BeamMath.V;
import com.dmzzero.charge.GatherMath;
import com.dragonminez.common.init.MainParticles;
import com.dragonminez.common.init.entities.ki.AbstractKiProjectile;
import com.dragonminez.common.init.entities.ki.KiWaveEntity;
import com.dragonminez.common.init.particles.KiSheddingParticle;
import com.dragonminez.common.init.particles.KiTrailParticle;
import com.dragonminez.common.stats.StatsCapability;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.stats.StatsProvider;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID, value = Dist.CLIENT)
public final class GatherEnergy {
    private static final double RANGE = 48;
    private static final int FLIGHT_TICKS = 10;
    private static final int MAX_FIGHTERS = 8;
    private static final double STREAK_DRAG = 0.95;
    private static final double SPARK_DRAG = 0.9;
    private static final double DUST_DRAG = 0.93;
    private static final float FIRST_PERSON_SPECK_SIZE = 0.4f;
    private static final float TRAIL_MIN_SCALE = 0.15f;
    private static final float TRAIL_SCALE_PER_STRENGTH = 0.2f;
    private static final float DUST_SCALE = 0.4f;
    private static final float[] WHITE = {1f, 1f, 1f};
    private static int specks;

    private GatherEnergy() {
    }

    private static boolean enabled() {
        try {
            return ZeroConfig.CLIENT.gather.get();
        } catch (IllegalStateException notLoaded) {
            return false;
        }
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || mc.player == null || mc.isPaused() || !enabled()) return;
        float startAt = ZeroConfig.CLIENT.gatherAt.get().floatValue();
        int fighters = 0;
        for (AbstractClientPlayer p : level.players()) {
            if (fighters >= MAX_FIGHTERS) break;
            if (p.distanceToSqr(mc.player) > RANGE * RANGE || p.isInvisibleTo(mc.player)) continue;
            StatsData d = StatsProvider.get(StatsCapability.INSTANCE, p).orElse(null);
            if (d == null) continue;
            var t = d.getTechniques();
            if (!(t.isTechniqueCharging() || t.isTechniqueChargeActive())) continue;
            float strength = GatherMath.strength(t.getTechniqueChargePercent(), startAt);
            if (strength <= 0) continue;
            fighters++;
            gather(mc, level, p, strength);
        }
    }

    private static void gather(Minecraft mc, ClientLevel level, AbstractClientPlayer p, float strength) {
        AbstractKiProjectile ball = Callouts.charging(p);
        Vec3 at = ball != null ? orbCentre(ball)
                : p.getEyePosition().add(p.getLookAngle().scale(0.7)).add(0, -0.4, 0);
        float[] colour = ball != null ? ball.getRgbColorBorder() : WHITE;
        V hands = new V(at.x, at.y, at.z);
        float size = p == mc.player && mc.options.getCameraType().isFirstPerson() ? FIRST_PERSON_SPECK_SIZE : 1f;
        RandomSource random = level.random;
        int n = Thinning.half(GatherMath.specks(strength));
        for (int i = 0; i < n; i++) {
            V dir = new V(random.nextGaussian(), random.nextGaussian() * 0.6, random.nextGaussian());
            V from = GatherMath.from(hands, dir, 1.6 + 1.6 * strength + random.nextDouble());
            boolean streak = i % 2 == 0;
            boolean dust = !streak && random.nextBoolean();
            SimpleParticleType type = streak ? MainParticles.KI_SHEDDING.get() : dust ? MainParticles.DUST.get() : MainParticles.KI_TRAIL.get();
            Particle speck = mc.particleEngine.createParticle(type, from.x(), from.y(), from.z(), 0, 0, 0);
            if (speck == null) continue;
            if (speck instanceof KiSheddingParticle shed) {
                shed.setKiColor(colour[0], colour[1], colour[2]);
            } else if (speck instanceof KiTrailParticle trail) {
                trail.setKiColor(colour[0], colour[1], colour[2]);
                trail.setKiScale(TRAIL_MIN_SCALE + TRAIL_SCALE_PER_STRENGTH * strength);
            } else {
                speck.scale(DUST_SCALE);
            }
            speck.scale(size);
            V vel = GatherMath.velocity(from, hands, FLIGHT_TICKS, streak ? STREAK_DRAG : dust ? DUST_DRAG : SPARK_DRAG);
            speck.setParticleSpeed(vel.x(), vel.y(), vel.z());
            speck.setLifetime(FLIGHT_TICKS);
            specks++;
        }
    }

    private static Vec3 orbCentre(AbstractKiProjectile ball) {
        if (ball instanceof KiWaveEntity) return ball.position();
        return ball.position().add(0, ball.getBbHeight() * 0.5, 0);
    }

    public static int specks() {
        return specks;
    }
}
