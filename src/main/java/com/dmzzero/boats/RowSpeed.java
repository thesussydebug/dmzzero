package com.dmzzero.boats;

import com.dmzzero.ZeroConfig;
import com.dmzzero.climb.SpeedBoost;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.Boat;

public final class RowSpeed {
    private RowSpeed() {
    }

    public static float push(Boat boat, Boat.Status status, float push) {
        if (status != Boat.Status.IN_WATER || !(boat.getControllingPassenger() instanceof Player rower)) return push;
        return (float) (push * SpeedBoost.of(rower, ZeroConfig.SERVER.rowSpeed, ZeroConfig.SERVER.rowMaxBoost));
    }
}
