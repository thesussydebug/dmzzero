package com.dmzzero.client;

import com.dmzzero.hud.HudSpot;
import com.dmzzero.hud.MasteryPlace;
import com.dragonminez.client.gui.hud.HudBar;
import com.dragonminez.client.gui.hud.HudRender;
import com.dragonminez.client.gui.hud.HudStyle;
import com.dragonminez.client.gui.hud.layout.HudElement;
import com.dragonminez.client.gui.hud.layout.HudLayout;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.server.util.BabaReviveService;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraftforge.client.gui.overlay.ForgeGui;

import java.util.ArrayList;
import java.util.List;

final class HudRow {
    static final int WHITE = 0xFFFFFF;
    private static final float TEXT_ROW = 10;
    private static final float TEXT_HEIGHT = 8;
    private static final float TEXT_GAP = 6;
    private static final int FORGE_RIGHT_HEIGHT = 39;

    private HudRow() {
    }

    static float scale(MasterySkin skin, int screenHeight, double size) {
        return HudLayout.unit(HudElement.MAIN, screenHeight) * skin.size() * (float) size;
    }

    static HudSpot place(MasteryPlace place, MasterySkin skin, float scale, int width, int height, List<HudSpot> taken) {
        float rowWidth = skin.frame().guiWidth() * scale, rowHeight = (TEXT_ROW + skin.frame().guiHeight()) * scale;
        int hungerRows = Minecraft.getInstance().gui instanceof ForgeGui gui ? gui.rightHeight : FORGE_RIGHT_HEIGHT;
        return HudSpot.at(place, rowWidth, rowHeight, width, height, hungerRows).clearOf(taken, place.top());
    }

    static List<HudSpot> taken(StatsData data, int width, int height) {
        List<HudElement> elements = new ArrayList<>(HudLayout.elements(HudStyle.current()));
        elements.removeIf(e -> e == HudElement.PARTY || e.isSkill());
        if (data != null && BabaReviveService.isTempReviveActive(data)) elements.add(HudElement.BABA_TIMER);
        List<HudSpot> taken = new ArrayList<>();
        for (HudElement element : elements) {
            HudLayout.Box box = HudLayout.resolve(element, width, height);
            if (box.visible()) taken.add(new HudSpot(box.x(), box.y(), box.width(), box.height()));
        }
        return taken;
    }

    static void draw(GuiGraphics g, HudSpot spot, float scale, MasterySkin skin, HudBar bar, String label, String value, int valueColor,
                     float share, int fill) {
        g.pose().pushPose();
        g.pose().translate(spot.x(), spot.y(), 0);
        g.pose().scale(scale, scale, 1);
        float width = skin.frame().guiWidth(), left = skin.slant();
        float room = width - left - HudRender.dmzWidth(value, 1) - TEXT_GAP;
        float fit = Math.min(1, room / Math.max(1, HudRender.dmzWidth(label, 1)));
        HudRender.dmzText(g, label, left, TEXT_HEIGHT * (1 - fit), fit, 0, WHITE, 1);
        HudRender.dmzText(g, value, width, 0, 1, 1, valueColor, 1);
        bar.update(share, 1);
        HudRender.sprite(g, skin.frame(), 0, TEXT_ROW, width, skin.frame().guiHeight(), WHITE, 1);
        bar.drawFill(g, skin.fill(), skin.shine(), skin.fillX(), TEXT_ROW + skin.fillY(), skin.fill().guiWidth(), skin.fill().guiHeight(), fill, 1);
        g.pose().popPose();
    }
}
