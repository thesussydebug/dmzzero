package com.dmzzero.twin;

import com.dmzzero.DMZZero;
import com.dmzzero.ZeroConfig;
import com.dmzzero.compat.OverhaulClash;
import com.dmzzero.status.TickCost;
import com.dragonminez.common.init.entities.ki.AbstractKiProjectile;
import com.dragonminez.common.init.entities.ki.KiWaveEntity;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.stats.techniques.KiAttackData;
import com.dragonminez.common.stats.techniques.PredefinedTechniques;
import com.dragonminez.common.stats.techniques.Techniques;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID)
public final class TwinFire {
    private static final int SOUND_EVERY = 5;
    private static final float VOLUME = 0.7f;
    private static final Map<AbstractKiProjectile, Fired> FIRED = new HashMap<>();
    private static final int COST = TickCost.id("beams.twin", FIRED::size);

    private static final class Fired {
        final KiAttackData first;
        final List<Joined> joined;
        final float added;
        final SoundEvent sound;
        Float clashing;

        Fired(KiAttackData first, List<Joined> joined, float added, SoundEvent sound) {
            this.first = first;
            this.joined = joined;
            this.added = added;
            this.sound = sound;
        }
    }

    private TwinFire() {
    }

    static void add(AbstractKiProjectile shot, KiAttackData first, List<Joined> joined, float added, SoundEvent own) {
        FIRED.put(shot, new Fired(first, joined, added, shot instanceof KiWaveEntity ? secondSound(own, joined) : null));
    }

    private static SoundEvent secondSound(SoundEvent own, List<Joined> joined) {
        return joined.stream().filter(j -> j.attack.getKiType() == KiAttackData.KiType.WAVE).map(j -> TwinSounds.fire(j.attack.getId()))
                .filter(sound -> sound != own).findFirst().orElse(null);
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || FIRED.isEmpty()) return;
        long start = TickCost.start();
        FIRED.entrySet().removeIf(e -> !step(e.getKey(), e.getValue()));
        TickCost.add(COST, start);
    }

    private static boolean step(AbstractKiProjectile shot, Fired fired) {
        if (shot.isRemoved()) return false;
        if (shot.isClashLocked()) {
            fired.clashing = shot.getKiDamage();
            return true;
        }
        if (fired.clashing != null) afterClash(shot, fired);
        if (fired.sound != null && shot.tickCount % SOUND_EVERY == 0 && shot.isFiring()) sound((KiWaveEntity) shot, fired.sound);
        return true;
    }

    private static void afterClash(AbstractKiProjectile shot, Fired fired) {
        if (OverhaulClash.present() && shot.getKiDamage() != fired.clashing) shot.setKiDamage(shot.getKiDamage() + fired.added);
        fired.clashing = null;
    }

    private static void sound(KiWaveEntity beam, SoundEvent sound) {
        Vec3 tip = beam.position().add(Vec3.directionFromRotation(beam.getXRot(), beam.getYRot()).scale(beam.getBeamLength()));
        beam.level().playSound(null, tip.x, tip.y, tip.z, sound, SoundSource.HOSTILE, VOLUME, 1f);
    }

    public static float push(AbstractKiProjectile shot, float burst) {
        Fired fired = shot == null ? null : FIRED.get(shot);
        if (fired == null || !OverhaulClash.weighsStats()) return burst;
        float share = 0f;
        for (Joined joined : fired.joined) share += joined.share;
        return TwinMath.push(burst, ZeroConfig.SERVER.twinOverhaulPush.get(), share);
    }

    public static int split(StatsData data, Entity shot, int xp) {
        Fired fired = FIRED.get(shot);
        if (fired == null || xp <= 0) return xp;
        Techniques techniques = data.getTechniques();
        List<Joined> learning = fired.joined.stream().filter(j -> j.tapped && learns(techniques, j.attack.getId())).toList();
        if (learning.isEmpty()) return xp;
        int learners = learning.size() + (learns(techniques, fired.first.getId()) ? 1 : 0);
        float left = xp;
        for (Joined joined : learning) {
            float share = TwinMath.xp(xp, joined.share, learners);
            techniques.addFractionalExperienceToTechnique(joined.attack.getId(), share);
            left -= share;
        }
        techniques.addFractionalExperienceToTechnique(fired.first.getId(), left);
        return 0;
    }

    private static boolean learns(Techniques techniques, String id) {
        return techniques.getUnlockedTechniques().containsKey(id) && !PredefinedTechniques.isPredefinedTechniqueId(id);
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        FIRED.clear();
    }
}
