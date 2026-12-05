package com.dmzzero.light;

import com.dmzzero.DMZZero;
import com.dmzzero.network.KiFlashS2C;
import com.dmzzero.network.ZeroNetwork;
import com.dragonminez.common.init.entities.ki.AbstractKiProjectile;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.level.ExplosionEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID)
public final class KiFlash {
    public static final double RANGE = 96;

    private KiFlash() {
    }

    @SubscribeEvent
    public static void onDetonate(ExplosionEvent.Detonate event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        if (!(event.getExplosion().getDirectSourceEntity() instanceof AbstractKiProjectile shot)) return;
        Vec3 at = event.getExplosion().getPosition();
        ZeroNetwork.sendAround(level, at, RANGE, new KiFlashS2C(at.x, at.y + 0.5, at.z, KiLightMath.flashLevel(shot.getSize())));
    }
}
