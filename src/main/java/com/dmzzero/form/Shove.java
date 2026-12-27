package com.dmzzero.form;

import com.dmzzero.Pvp;
import com.dmzzero.duel.Duels;
import com.dragonminez.common.combat.logic.player.TargetHelper;
import com.dragonminez.common.init.entities.dragon.DragonWishEntity;
import com.dragonminez.server.events.players.combat.KnockbackHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

public final class Shove {
    private static LivingEntity pusher;

    private Shove() {
    }

    public static boolean shovable(ServerPlayer source, LivingEntity e) {
        if (e == source || !e.isAlive() || e.isSpectator() || e.isRemoved() || e instanceof DragonWishEntity) return false;
        if (e.isPassenger() && e.getVehicle() == source) return false;
        if (e instanceof ServerPlayer p && (Duels.keptApart(source, p) || Duels.countingDown(source, p))) return false;
        TargetHelper.Relation rel = TargetHelper.getRelation(source, e);
        if (e instanceof Player p) return !p.isCreative() && rel == TargetHelper.Relation.HOSTILE && !Pvp.shielded(source, p);
        return rel != TargetHelper.Relation.FRIENDLY;
    }

    public static void push(LivingEntity source, LivingEntity target, Vec3 knock) {
        LivingEntity before = pusher;
        pusher = source;
        try {
            KnockbackHelper.apply(target, knock);
        } finally {
            pusher = before;
        }
    }

    static LivingEntity pusher() {
        return pusher;
    }
}
