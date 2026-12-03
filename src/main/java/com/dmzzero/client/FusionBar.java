package com.dmzzero.client;

import com.dmzzero.DMZZero;
import com.dmzzero.ZeroConfig;
import com.dmzzero.hud.BarColor;
import com.dmzzero.hud.FusionClock;
import com.dmzzero.hud.HudSpot;
import com.dmzzero.kishare.StreamMath;
import com.dragonminez.client.gui.hud.HudBar;
import com.dragonminez.client.gui.hud.HudStatNumberAnimator;
import com.dragonminez.client.gui.hud.HudStyle;
import com.dragonminez.common.stats.StatsCapability;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.stats.StatsProvider;
import com.dragonminez.common.stats.character.Status;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;
import java.util.UUID;

@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID, value = Dist.CLIENT)
public final class FusionBar {
    private static final FusionClock CLOCK = new FusionClock();
    private static final HudBar BAR = new HudBar(HudStatNumberAnimator.StatKind.KI);
    private static int drawn;
    private static int shownTicks;
    private static HudSpot spot;
    private static StatsData fused;

    private FusionBar() {
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        StatsData own = own(mc);
        if (own == null || !own.getStatus().isFused()) {
            fused = null;
            CLOCK.reset();
            return;
        }
        StatsData now = fused(mc, own);
        if (now != null) fused = now;
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onRenderGui(RenderGuiEvent.Post event) {
        spot = null;
        Minecraft mc = Minecraft.getInstance();
        if (fused == null || mc.player == null || mc.level == null || mc.options.hideGui || !ZeroConfig.CLIENT.fusionBar.get()) return;
        int left = CLOCK.left(fused.getStatus().getFusionTimer(), mc.level.getGameTime());
        if (left <= 0) return;
        StatsData own = own(mc);
        MasterySkin skin = MasterySkin.of(HudStyle.current());
        int width = event.getWindow().getGuiScaledWidth(), height = event.getWindow().getGuiScaledHeight();
        float scale = HudRow.scale(skin, height, ZeroConfig.CLIENT.fusionBarSize.get());
        List<HudSpot> taken = HudRow.taken(own, width, height);
        if (MasteryBar.spot() != null) taken.add(MasteryBar.spot());
        spot = HudRow.place(ZeroConfig.CLIENT.fusionBarPlace.get(), skin, scale, width, height, taken);
        drawn++;
        shownTicks = left;
        int fill = BarColor.visible(StreamMath.hex(fused.getCharacter().getActiveAuraColor(), HudRow.WHITE));
        HudRow.draw(event.getGuiGraphics(), spot, scale, skin, BAR, name(fused.getStatus()), FusionClock.text(left), HudRow.WHITE,
                FusionClock.share(left, CLOCK.longest()), fill);
    }

    private static StatsData own(Minecraft mc) {
        return mc.player == null ? null : StatsProvider.get(StatsCapability.INSTANCE, mc.player).orElse(null);
    }

    private static StatsData fused(Minecraft mc, StatsData own) {
        if (own.getStatus().isFusionLeader()) return own;
        UUID partner = own.getStatus().getFusionPartnerUUID();
        Player leader = partner == null ? null : mc.level.getPlayerByUUID(partner);
        return leader == null ? null : StatsProvider.get(StatsCapability.INSTANCE, leader).orElse(null);
    }

    private static String name(Status status) {
        String name = status.getFusionName();
        return name == null || name.isBlank() ? Component.translatableWithFallback("hud.dmzzero.fusion", "Fusion").getString() : name;
    }

    public static int drawn() {
        return drawn;
    }

    public static int shownTicks() {
        return shownTicks;
    }

    public static HudSpot spot() {
        return spot;
    }
}
