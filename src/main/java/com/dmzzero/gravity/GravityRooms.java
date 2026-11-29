package com.dmzzero.gravity;

import com.dmzzero.ZeroConfig;
import com.dmzzero.status.TickCost;
import com.dragonminez.common.init.block.entity.GravityDeviceBlockEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.AABB;

// dmz's gravity device burns star energy for as long as it's on, in an empty room too, so it's switched off once no
// player has been in its room for a while, and the players in it are warned before the energy runs out (mixin/GravityDeviceMixin)
public final class GravityRooms {
    private static final int COST = TickCost.id("world.gravityRoom");
    private static int warnings;

    private GravityRooms() {
    }

    /** Called once a second for a switched-on device. Returns the seconds its room has now been empty. */
    public static int check(GravityDeviceBlockEntity device, ServerLevel level, AABB room, int emptyBefore) {
        if (!ZeroConfig.SERVER.gravityRoomOff.get()) return 0;
        long start = TickCost.start();
        int empty = occupied(level, room) ? 0 : emptyBefore + 1;
        if (empty >= ZeroConfig.SERVER.gravityRoomEmptySeconds.get()) {
            device.applyMenuInput(false, device.getTargetGravity());
            empty = 0;
        }
        TickCost.add(COST, start);
        return empty;
    }

    /**
     * Called once a second for a switched-on device with the energy it had a second ago, the energy it has now and what it
     * burns a second. Returns whether anyone has been warned that it's nearly out: in an empty room nobody has, so whoever
     * walks in hears it.
     */
    public static boolean fuel(ServerLevel level, AABB room, int before, int now, double burns, boolean warned) {
        if (!ZeroConfig.SERVER.gravityFuelWarning.get()) return false;
        long start = TickCost.start();
        FuelMath.Step step = FuelMath.step(before, now, burns, ZeroConfig.SERVER.gravityFuelSeconds.get(), warned);
        boolean told = step.warn() ? warn(level, room, step.secondsLeft()) : step.warned();
        TickCost.add(COST, start);
        return told;
    }

    private static boolean warn(ServerLevel level, AABB room, int secondsLeft) {
        Component line = Component.translatableWithFallback("message.dmzzero.gravity.fuel",
                "The Gravity Device runs out of star energy in about %ss.", secondsLeft).withStyle(ChatFormatting.GOLD);
        boolean heard = false;
        for (ServerPlayer player : level.players()) {
            if (!inside(player, room)) continue;
            player.displayClientMessage(line, true);
            player.playNotifySound(SoundEvents.NOTE_BLOCK_BIT.value(), SoundSource.BLOCKS, 1.0f, 0.6f);
            heard = true;
        }
        if (heard) warnings++;
        return heard;
    }

    private static boolean occupied(ServerLevel level, AABB room) {
        for (ServerPlayer player : level.players()) if (inside(player, room)) return true;
        return false;
    }

    // by position, the same way dmz decides who feels the room's gravity
    private static boolean inside(ServerPlayer player, AABB room) {
        return player.isAlive() && !player.isSpectator() && room.contains(player.position());
    }

    /** How many times a room with someone in it was warned, for the tests. */
    public static int warnings() {
        return warnings;
    }
}
