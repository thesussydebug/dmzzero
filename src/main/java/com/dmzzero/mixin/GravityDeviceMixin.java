package com.dmzzero.mixin;

import com.dmzzero.gravity.GravityPull;
import com.dmzzero.gravity.GravityRooms;
import com.dragonminez.common.config.GeneralServerConfig;
import com.dragonminez.common.init.block.entity.GravityDeviceBlockEntity;
import com.dragonminez.server.energy.StarEnergyStorage;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// once a second, a switched-on gravity device checks whether anyone is still in its room and whether its energy is nearly out
@Mixin(value = GravityDeviceBlockEntity.class, remap = false)
public abstract class GravityDeviceMixin {
    @Unique
    private int dmzzero$ticks;
    @Unique
    private int dmzzero$emptySeconds;
    @Unique
    private int dmzzero$energy;
    @Unique
    private boolean dmzzero$warned;
    @Shadow
    @Final
    private StarEnergyStorage energyStorage;
    @Shadow
    private boolean running;

    @Shadow
    private static GeneralServerConfig.GravityConfig cfg() {
        throw new AssertionError();
    }

    @Shadow
    private AABB roomAABB() {
        throw new AssertionError();
    }

    @Inject(method = "tick", at = @At("RETURN"), require = 0)
    private void dmzzero$pull(Level level, BlockPos pos, BlockState state, CallbackInfo ci) {
        if (!running || !(level instanceof ServerLevel server)) return;
        GravityPull.running(server, roomAABB(), ((GravityDeviceBlockEntity) (Object) this).getTargetGravity());
    }

    @Inject(method = "tick", at = @At("RETURN"), require = 0)
    private void dmzzero$offWhenEmpty(Level level, BlockPos pos, BlockState state, CallbackInfo ci) {
        if (!(level instanceof ServerLevel server) || ++dmzzero$ticks < 20) return;
        dmzzero$ticks = 0;
        GravityDeviceBlockEntity device = (GravityDeviceBlockEntity) (Object) this;
        boolean on = device.isActive() && device.isRoomValid();
        int energy = energyStorage.getEnergyStored();
        dmzzero$warned = on && GravityRooms.fuel(server, roomAABB(), dmzzero$energy, energy,
                cfg().getDeviceEnergyPerGravityPerSecond() * device.getTargetGravity(), dmzzero$warned);
        dmzzero$energy = energy;
        dmzzero$emptySeconds = on ? GravityRooms.check(device, server, roomAABB(), dmzzero$emptySeconds) : 0;
    }
}
