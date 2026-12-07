package com.dmzzero.mixin;

import com.dmzzero.charge.ChargeCancel;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.server.events.players.TickHandler;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(value = TickHandler.class, remap = false)
public abstract class TickHandlerChargeMixin {
    @ModifyVariable(method = "handleTechniqueCharge", at = @At("STORE"), name = "effectiveWhole", require = 0)
    private static int dmzzero$paid(int whole, ServerPlayer player, StatsData data) {
        ChargeCancel.paid(player, data, whole);
        return whole;
    }
}
