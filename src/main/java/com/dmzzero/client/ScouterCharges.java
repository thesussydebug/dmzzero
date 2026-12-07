package com.dmzzero.client;

import com.dmzzero.DMZZero;
import com.dmzzero.ZeroConfig;
import com.dmzzero.callout.TechniqueNames;
import com.dmzzero.scouter.ScouterMath;
import com.dmzzero.scouter.Scouters;
import com.dragonminez.common.racial.impl.GlindDivinity;
import com.dragonminez.common.stats.StatsCapability;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.stats.StatsProvider;
import com.dragonminez.common.stats.techniques.Techniques;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;

@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID, value = Dist.CLIENT)
public final class ScouterCharges {
    private static final int MOST = 8;
    private static final int LINES_UP = 1;
    private static final int READING_TICKS = 10;
    private static final Map<Integer, Reading> BALLS = new HashMap<>();
    private static int drawn;
    private static String lastText = "";

    private record Reading(float share, long at) {
    }

    private ScouterCharges() {
    }

    public static void ball(int holder, float share) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null && Float.isFinite(share)) BALLS.put(holder, new Reading(Mth.clamp(share, 0f, 1f), mc.level.getGameTime()));
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || !ZeroConfig.CLIENT.chargeLabels.get()) return;
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer me = mc.player;
        if (me == null || mc.level == null || mc.options.hideGui || !ZeroConfig.read(ZeroConfig.SERVER.scouterCharges, false)) return;
        long now = mc.level.getGameTime();
        BALLS.values().removeIf(r -> now - r.at > READING_TICKS);
        ScouterMath.Channel channel = Scouters.wearing(me);
        if (channel == null) return;
        double range = ZeroConfig.read(ZeroConfig.SERVER.scouterReadRange, 64);
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        int shown = 0;
        for (Player p : mc.level.players()) {
            if (shown >= MOST) break;
            if (p == me || p.distanceToSqr(me) > range * range) continue;
            String text = text(p, me);
            if (text == null) continue;
            ScouterClient.label(event.getPoseStack(), event.getCamera(), buffers, above(p, event.getPartialTick()), text, LINES_UP, 255, channel.color);
            shown++;
            drawn++;
            lastText = text;
        }
        if (shown > 0) buffers.endBatch();
    }

    private static Vec3 above(Player p, float partial) {
        if (Callouts.shownOver(p) == null) return ScouterClient.overHead(p, partial);
        return p.getPosition(partial).add(0, p.getBbHeight() + Callouts.topAboveHead(), 0);
    }

    static String text(Player target, Player reader) {
        if (!target.isAlive() || target.isSpectator() || Scouters.cloaked(target) || GlindDivinity.isHiddenFrom(target, reader)) return null;
        String technique = technique(target);
        return technique != null ? technique : ball(target);
    }

    private static String technique(Player target) {
        StatsData data = StatsProvider.get(StatsCapability.INSTANCE, target).orElse(null);
        if (data == null) return null;
        Techniques t = data.getTechniques();
        String id = t.getChargingTechniqueId();
        float percent = t.getTechniqueChargePercent();
        if (id == null || id.isEmpty() || !t.isTechniqueCharging() || !(percent > 0f)) return null;
        return ScouterMath.charge(TechniqueNames.realName(target, id).getString(), percent);
    }

    private static String ball(Player target) {
        Reading r = BALLS.get(target.getId());
        if (r == null || target.level().getGameTime() - r.at > READING_TICKS) return null;
        String name = Component.translatableWithFallback("hud.dmzzero.scouter.charged_ball", "Charged ball").getString();
        return ScouterMath.charge(name, r.share * 100f);
    }

    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        BALLS.clear();
    }

    public static int ballsHeard() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return 0;
        long now = mc.level.getGameTime();
        return (int) BALLS.values().stream().filter(r -> now - r.at <= READING_TICKS).count();
    }

    public static int drawn() {
        return drawn;
    }

    public static String lastText() {
        return lastText;
    }
}
