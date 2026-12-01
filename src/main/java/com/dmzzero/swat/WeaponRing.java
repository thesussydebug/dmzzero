package com.dmzzero.swat;

import com.dmzzero.DMZZero;
import com.dmzzero.ZeroConfig;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID)
public final class WeaponRing {
    private static int rings;
    private static Integer testMinPower;

    private WeaponRing() {
    }

    public static void setTestMinPower(Integer min) {
        testMinPower = min;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
    public static void onDamage(LivingDamageEvent event) {
        LivingEntity target = event.getEntity();
        if (!(target.level() instanceof ServerLevel level) || !ZeroConfig.SERVER.weaponRing.get()) return;
        if (!(event.getSource().getDirectEntity() instanceof LivingEntity attacker) || !melee(event.getSource()) || !armed(attacker)) return;
        if (!SwatMath.strongEnough(event.getAmount(), target.getMaxHealth(), ZeroConfig.SERVER.weaponRingMaxShare.get())) return;
        if (!farStronger(target, attacker)) return;
        ring(level, target, attacker);
    }

    private static boolean melee(DamageSource source) {
        return source.is(DamageTypes.PLAYER_ATTACK) || source.is(DamageTypes.MOB_ATTACK) || source.is(DamageTypes.MOB_ATTACK_NO_AGGRO);
    }

    private static boolean armed(LivingEntity attacker) {
        ItemStack weapon = attacker.getMainHandItem();
        return !weapon.isEmpty() && weapon.getAttributeModifiers(EquipmentSlot.MAINHAND).containsKey(Attributes.ATTACK_DAMAGE);
    }

    private static boolean farStronger(LivingEntity target, LivingEntity attacker) {
        double theirs = ArrowBounce.power(attacker);
        int min = testMinPower != null ? testMinPower : ZeroConfig.SERVER.weaponRingMinPower.get();
        return ArrowMath.bounces(ArrowBounce.power(target), theirs, theirs > 0, ZeroConfig.SERVER.weaponRingRatio.get(), min);
    }

    private static void ring(ServerLevel level, LivingEntity target, LivingEntity attacker) {
        Vec3 toward = attacker.position().subtract(target.position()).multiply(1, 0, 1).normalize().scale(target.getBbWidth() * 0.5);
        Vec3 at = target.position().add(toward.x, target.getBbHeight() * 0.65, toward.z);
        level.sendParticles(ParticleTypes.CRIT, at.x, at.y, at.z, 6, 0.1, 0.1, 0.1, 0.3);
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, at.x, at.y, at.z, 4, 0.1, 0.1, 0.1, 0.3);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 0.2f, 1.8f);
        rings++;
    }

    public static int rings() {
        return rings;
    }
}
