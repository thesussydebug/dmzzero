package com.dmzzero.compat.journeymap;

import com.dmzzero.command.ZeroCommand;
import com.dmzzero.scouter.Scouters;
import com.dragonminez.common.racial.impl.GlindDivinity;
import net.minecraft.world.entity.player.Player;

final class Radar {

    private Radar() {
    }

    static boolean hides(Player target, Player viewer, boolean opsSee) {
        if (opsSee && viewer.hasPermissions(ZeroCommand.OPS)) return false;
        return Scouters.cloaked(target) || GlindDivinity.isHiddenFrom(target, viewer);
    }
}
