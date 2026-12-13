package com.dmzzero.compat;

import dev.ftb.mods.ftbchunks.api.FTBChunksAPI;
import dev.ftb.mods.ftbchunks.api.Protection;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;

final class FtbClaims {
    private FtbClaims() {
    }

    static boolean refuses(ServerPlayer player, BlockPos pos) {
        return prevents(player, pos, Protection.EDIT_BLOCK, null);
    }

    static boolean refusesEntity(ServerPlayer player, Entity target) {
        return prevents(player, target.blockPosition(), Protection.INTERACT_ENTITY, target);
    }

    private static boolean prevents(ServerPlayer player, BlockPos pos, Protection protection, Entity target) {
        FTBChunksAPI.API api = FTBChunksAPI.api();
        return api.isManagerLoaded()
                && api.getManager().shouldPreventInteraction(player, InteractionHand.MAIN_HAND, pos, protection, target);
    }
}
