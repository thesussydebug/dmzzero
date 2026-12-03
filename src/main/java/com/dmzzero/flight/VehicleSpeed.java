package com.dmzzero.flight;

import com.dmzzero.ZeroConfig;
import com.dragonminez.common.init.entities.CC576Entity;
import com.dragonminez.common.init.entities.CarEntity;
import com.dragonminez.common.init.entities.FriezaCapsuleEntity;
import com.dragonminez.common.init.entities.SpacePodEntity;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.common.ForgeConfigSpec;
import org.jetbrains.annotations.Nullable;

public final class VehicleSpeed {
    private static final double DMZ_SPEED = 1.0;

    private VehicleSpeed() {
    }

    public static double share(Entity vehicle) {
        ForgeConfigSpec.DoubleValue setting = setting(vehicle);
        return setting == null ? DMZ_SPEED : ZeroConfig.read(setting, DMZ_SPEED);
    }

    @Nullable
    static ForgeConfigSpec.DoubleValue setting(Entity vehicle) {
        if (Nimbus.is(vehicle)) return ZeroConfig.SERVER.nimbusSpeed;
        if (vehicle instanceof CarEntity) return ZeroConfig.SERVER.carSpeed;
        if (vehicle instanceof CC576Entity) return ZeroConfig.SERVER.capsuleCorpSpeed;
        if (vehicle instanceof SpacePodEntity) return ZeroConfig.SERVER.spacePodSpeed;
        if (vehicle instanceof FriezaCapsuleEntity) return ZeroConfig.SERVER.friezaCapsuleSpeed;
        return null;
    }
}
