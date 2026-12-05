package com.dmzzero.client;

import com.dmzzero.DMZZero;
import com.dmzzero.ZeroConfig;
import com.dmzzero.hud.HudSpot;
import com.dmzzero.hud.MasteryPlace;
import com.dragonminez.client.gui.hud.HudRender;
import com.dragonminez.client.gui.hud.HudStyle;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;

@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID, value = Dist.CLIENT)
public final class TechniqueSetHud {
    private static final int LABEL = 0xA8A8A8;
    private static final int NAME = 0xFFD200;
    private static final float TEXT_HEIGHT = 9;
    private static final int HOTBAR_HALF = 91;
    private static final int HOTBAR_HEIGHT = 23;
    private static final int OFFHAND = 29;
    private static String drawn;

    private TechniqueSetHud() {
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onRenderGui(RenderGuiEvent.Post event) {
        drawn = null;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui || mc.player.isSpectator() || !ZeroConfig.CLIENT.techniqueSetName.get()) return;
        String set = ClientTechniqueSets.inSlots();
        if (set == null) return;
        Component line = Component.translatableWithFallback("hud.dmzzero.technique_set", "Technique Set: %s",
                Component.literal(set).withStyle(Style.EMPTY.withColor(NAME)));
        int width = event.getWindow().getGuiScaledWidth(), height = event.getWindow().getGuiScaledHeight();
        float scale = HudRow.scale(MasterySkin.of(HudStyle.current()), height, 1);
        HudSpot spot = HudSpot.at(MasteryPlace.BOTTOM_LEFT, HudRender.dmzWidth(line.getString(), scale), TEXT_HEIGHT * scale, width, height, 0)
                .clearOf(taken(width, height), false);
        HudRender.dmzText(event.getGuiGraphics(), line, spot.x(), spot.y(), scale, 0, LABEL, 1);
        drawn = set;
    }

    private static List<HudSpot> taken(int width, int height) {
        List<HudSpot> taken = HudRow.taken(ClientTechniqueSets.stats(), width, height);
        taken.add(new HudSpot(width / 2f - HOTBAR_HALF - OFFHAND, height - HOTBAR_HEIGHT, HOTBAR_HALF * 2 + OFFHAND, HOTBAR_HEIGHT));
        if (MasteryBar.spot() != null) taken.add(MasteryBar.spot());
        if (FusionBar.spot() != null) taken.add(FusionBar.spot());
        return taken;
    }

    static String drawn() {
        return drawn;
    }
}
