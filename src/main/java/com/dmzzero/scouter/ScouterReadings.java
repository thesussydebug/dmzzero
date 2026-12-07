package com.dmzzero.scouter;

import com.dmzzero.ZeroConfig;
import com.dmzzero.network.BallReadingS2C;
import com.dmzzero.network.ClashReadingS2C;
import com.dmzzero.network.ZeroNetwork;
import com.dragonminez.common.combat.clash.BeamClash;
import com.dragonminez.common.racial.impl.GlindDivinity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

public final class ScouterReadings {
    private static final int EVERY_TICKS = 4;
    private static int sent;

    private ScouterReadings() {
    }

    public static void ball(ServerPlayer holder, float share) {
        ServerLevel level = holder.serverLevel();
        if (!ZeroConfig.SERVER.scouterCharges.get() || level.getGameTime() % EVERY_TICKS != 0) return;
        BallReadingS2C msg = new BallReadingS2C(holder.getId(), share);
        for (ServerPlayer p : readers(level, holder.position(), List.of(holder))) send(p, msg);
    }

    public static void clash(BeamClash clash, ServerLevel level) {
        if (!ZeroConfig.SERVER.scouterClashes.get() || level.getGameTime() % EVERY_TICKS != 0 || clash.isEnded()) return;
        LivingEntity a = clash.a().owner(), b = clash.b().owner();
        Vec3 at = clash.clashPoint();
        if (a == null || b == null || at == null) return;
        float size = Math.max(clash.a().beam().getSize(), clash.b().beam().getSize());
        Vec3 first = a.position().add(0, a.getBbHeight() / 2, 0);
        ClashReadingS2C msg = new ClashReadingS2C(clash.a().beam().getId(), at.x, at.y, at.z, size, a.getName().getString(), b.getName().getString(),
                clash.advantageFor(a), first.x, first.y, first.z);
        for (ServerPlayer p : readers(level, at, List.of(a, b))) send(p, msg);
    }

    public static List<ServerPlayer> readers(ServerLevel level, Vec3 at, List<LivingEntity> read) {
        double range = ZeroConfig.SERVER.scouterReadRange.get();
        List<ServerPlayer> out = new ArrayList<>();
        for (ServerPlayer p : level.players()) {
            if (read.contains(p) || p.distanceToSqr(at) > range * range || Scouters.wearing(p) == null) continue;
            if (read.stream().noneMatch(e -> Scouters.cloaked(e) || GlindDivinity.isHiddenFrom(e, p))) out.add(p);
        }
        return out;
    }

    private static void send(ServerPlayer p, Object msg) {
        ZeroNetwork.send(p, msg);
        sent++;
    }

    public static int sent() {
        return sent;
    }
}
