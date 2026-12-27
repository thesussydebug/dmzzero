package com.dmzzero.potential;

import com.dmzzero.chamber.ChamberVisits;
import com.dmzzero.chamber.TrainingPay;
import com.dmzzero.compat.BattlePowerTp;
import com.dmzzero.compat.DmzUltra;
import com.dmzzero.diary.Diaries;
import com.dragonminez.common.events.DMZEvent;
import com.dragonminez.common.stats.character.Resources;
import net.minecraft.server.level.ServerPlayer;

public final class UltraTp {
    private static final int MOST = 100_000_000;
    private static final ThreadLocal<int[]> DEPTH = ThreadLocal.withInitial(() -> new int[1]);

    private UltraTp() {
    }

    public static boolean late() {
        return DEPTH.get()[0] > 0 && (DmzUltra.installed() || BattlePowerTp.installed());
    }

    public static void enter() {
        DEPTH.get()[0]++;
    }

    public static void leave() {
        int[] depth = DEPTH.get();
        if (depth[0] > 0) depth[0]--;
    }

    public static void apply(DMZEvent.TPGainEvent event) {
        if (late() && !BattlePowerTp.installed() && event.getPlayer() instanceof ServerPlayer player) pay(player, event);
    }

    public static void settle(Resources points, double before, DMZEvent.TPGainEvent event) {
        double gained = points.getTrainingPointsExact() - before;
        if (gained < 1 || !BattlePowerTp.installed() || !(event.getPlayer() instanceof ServerPlayer player)) return;
        int counted = (int) Math.min(gained, MOST);
        DMZEvent.TPGainEvent total = new DMZEvent.TPGainEvent(player, event.getOldValue(), counted, event.getShareWithParty(), event.isPreBoosted());
        pay(player, total);
        double paid = gained > MOST ? gained * total.getTpGain() / counted : total.getTpGain();
        points.setTrainingPointsExact(before + paid);
    }

    private static void pay(ServerPlayer player, DMZEvent.TPGainEvent event) {
        PotentialEvents.scale(player, event);
        TrainingPay.cutTp(event);
        Diaries.gained(player, event.getTpGain());
        ChamberVisits.gained(player, event.getTpGain());
    }
}
