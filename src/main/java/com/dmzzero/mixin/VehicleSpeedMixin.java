package com.dmzzero.mixin;

import com.dmzzero.flight.VehicleSpeed;
import com.dragonminez.common.init.entities.vehicle.VehicleEntity;
import com.dragonminez.common.init.entities.vehicle.VehicleProperties;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(value = VehicleEntity.class, remap = false)
public abstract class VehicleSpeedMixin {
    private static final String PROPERTIES = "Lcom/dragonminez/common/init/entities/vehicle/VehicleProperties;";
    private static final String BOOST = "Lcom/dragonminez/common/init/entities/vehicle/VehicleProperties$Boost;";

    @ModifyVariable(method = "horizontalMotion", name = "speed", require = 0,
            at = @At(value = "INVOKE_ASSIGN", target = PROPERTIES + "speed()D"))
    private double dmzzero$speed(double speed) {
        return speed * VehicleSpeed.share((VehicleEntity) (Object) this);
    }

    @Redirect(method = "flightVertical", require = 0, at = @At(value = "INVOKE", target = PROPERTIES + "verticalSpeed()D"))
    private double dmzzero$climb(VehicleProperties properties) {
        return properties.verticalSpeed() * VehicleSpeed.share((VehicleEntity) (Object) this);
    }

    @Redirect(method = "tickBoost", require = 0, at = @At(value = "INVOKE", target = BOOST + "initial()D"))
    private double dmzzero$boost(VehicleProperties.Boost boost) {
        return boost.initial() * VehicleSpeed.share((VehicleEntity) (Object) this);
    }

    @Redirect(method = "tickBoost", require = 0, at = @At(value = "INVOKE", target = BOOST + "sustain()D"))
    private double dmzzero$boostHeld(VehicleProperties.Boost boost) {
        return boost.sustain() * VehicleSpeed.share((VehicleEntity) (Object) this);
    }
}
