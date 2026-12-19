package com.dmzzero.potential;

import com.dmzzero.chamber.ChamberVisits;
import com.dmzzero.chamber.TrainingPay;
import com.dmzzero.compat.DmzUltra;
import com.dmzzero.diary.Diaries;
import com.dragonminez.common.events.DMZEvent;
import net.minecraft.server.level.ServerPlayer;

public final class UltraTp {
    private static final ThreadLocal<int[]> DEPTH = ThreadLocal.withInitial(() -> new int[1]);

    private UltraTp() {
    }

    public static boolean late() {
        return DEPTH.get()[0] > 0 && DmzUltra.installed();
    }

    public static void enter() {
        DEPTH.get()[0]++;
    }

    public static void leave() {
        int[] depth = DEPTH.get();
        if (depth[0] > 0) depth[0]--;
    }

    public static void apply(DMZEvent.TPGainEvent event) {
        if (!late() || !(event.getPlayer() instanceof ServerPlayer player)) return;
        PotentialEvents.scale(player, event);
        TrainingPay.cutTp(event);
        Diaries.gained(player, event.getTpGain());
        ChamberVisits.gained(player, event.getTpGain());
    }
}
