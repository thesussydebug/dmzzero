package com.dmzzero.chamber;

import com.dmzzero.ZeroConfig;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

public final class ChamberMastery {

    private ChamberMastery() {
    }

    public static double passive(LivingEntity entity, double amount) {
        if (!(entity instanceof Player p) || p.level().isClientSide()) return amount;
        return ChamberMath.passiveMastery(amount, ChamberDepths.inChamber(p), ZeroConfig.SERVER.chamberMastery.get());
    }
}
