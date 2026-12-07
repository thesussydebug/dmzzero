package com.dmzzero.beam;

import com.dmzzero.DMZZero;
import com.dmzzero.ZeroConfig;
import com.dmzzero.beam.BeamMath.V;
import com.dmzzero.smash.Smashes;
import com.dragonminez.common.events.DMZEvent;
import com.dragonminez.common.stats.techniques.KiAttackData;
import com.dragonminez.server.events.players.combat.KnockbackHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID)
public final class BeamRecoil {
    private static final double NEGLIGIBLE_PUSH = 0.02;

    private BeamRecoil() {
    }

    @SubscribeEvent
    public static void onKiFire(DMZEvent.KiAttackFireEvent event) {
        if (!(event.getPlayer() instanceof ServerPlayer p) || !ZeroConfig.SERVER.beamRecoil.get()) return;
        KiAttackData data = event.getKiAttack();
        if (data == null || data.getKiType() == null) return;
        recoil(p, data.getKiType().name(), data.getActualSize(), KiAttackData.getDefaultSizeForType(data.getKiType()), event.getChargeMultiplier());
    }

    public static V recoil(ServerPlayer p, String kiType, float size, float defaultSize, float charge) {
        double strength = RecoilMath.strength(kiType, size, defaultSize, charge, ZeroConfig.SERVER.recoilStrength.get());
        Vec3 look = p.getLookAngle();
        boolean onGround = p.onGround();
        V push = RecoilMath.push(new V(look.x, look.y, look.z), strength, onGround);
        if (push.length() < NEGLIGIBLE_PUSH) return push;
        kickBack(p, new Vec3(push.x(), push.y(), push.z()));
        p.hurtMarked = true;
        if (push.y() > 0) p.resetFallDistance();
        return push;
    }

    private static void kickBack(ServerPlayer p, Vec3 motion) {
        Smashes.quietly(() -> KnockbackHelper.apply(p, motion));
    }
}
