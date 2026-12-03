package com.dmzzero.lift;

import com.dmzzero.duel.Duels;
import com.dmzzero.realm.Battles;
import com.dmzzero.realm.NullRealm;
import net.minecraft.server.level.ServerPlayer;

public final class Arenas {
    private Arenas() {
    }

    public static boolean holds(ServerPlayer p) {
        return Duels.inDuel(p) || Battles.involved(p) || NullRealm.in(p);
    }
}
