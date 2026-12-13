package com.dmzzero.compat;

import dev.ftb.mods.ftbchunks.FTBChunksWorldConfig;
import dev.ftb.mods.ftbchunks.api.ClaimedChunk;
import dev.ftb.mods.ftbchunks.api.FTBChunksAPI;
import dev.ftb.mods.ftbchunks.data.PvPMode;
import dev.ftb.mods.ftblibrary.math.ChunkDimPos;
import net.minecraft.world.entity.player.Player;

final class FtbPvp {
    private FtbPvp() {
    }

    static boolean blocks(Player attacker, Player victim) {
        PvPMode mode = FTBChunksWorldConfig.PVP_MODE.get();
        if (mode == PvPMode.ALWAYS) return false;
        FTBChunksAPI.API api = FTBChunksAPI.api();
        if (!api.isManagerLoaded()) return false;
        return shielded(api, mode, attacker) || shielded(api, mode, victim);
    }

    private static boolean shielded(FTBChunksAPI.API api, PvPMode mode, Player player) {
        ClaimedChunk chunk = api.getManager().getChunk(new ChunkDimPos(player.level(), player.blockPosition()));
        return chunk != null && (mode == PvPMode.NEVER || !chunk.getTeamData().allowPVP());
    }
}
