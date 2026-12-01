package com.dmzzero.client;

import com.dmzzero.DMZZero;
import com.dmzzero.ZeroConfig;
import com.dmzzero.hud.BarColor;
import com.dmzzero.hud.HudSpot;
import com.dmzzero.hud.MasteryPlace;
import com.dmzzero.impact.FirstMoment;
import com.dmzzero.impact.ImpactLookup;
import com.dragonminez.client.gui.hud.HudBar;
import com.dragonminez.client.gui.hud.HudRender;
import com.dragonminez.client.gui.hud.HudStatNumberAnimator;
import com.dragonminez.client.gui.hud.HudStyle;
import com.dragonminez.client.gui.hud.layout.HudElement;
import com.dragonminez.client.gui.hud.layout.HudLayout;
import com.dragonminez.common.config.FormConfig;
import com.dragonminez.common.stats.StatsCapability;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.stats.StatsProvider;
import com.dragonminez.common.stats.character.Character;
import com.dragonminez.server.util.BabaReviveService;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;

@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID, value = Dist.CLIENT)
public final class MasteryBar {
    private static final float TEXT_ROW = 10;
    private static final float TEXT_HEIGHT = 8;
    private static final float TEXT_GAP = 6;
    private static final int WHITE = 0xFFFFFF;
    private static final int MASTERED = 0xFFC83C;
    private static HudBar bar = newBar();
    private static String barForm = "";
    private static int drawn;
    private static double shown;
    private static HudSpot spot;

    private MasteryBar() {
    }

    @SubscribeEvent
    public static void onRenderGui(RenderGuiEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui || mc.player.isSpectator() || !ZeroConfig.CLIENT.masteryBar.get()) return;
        StatsData data = StatsProvider.get(StatsCapability.INSTANCE, mc.player).orElse(null);
        double share = data == null ? -1 : share(data);
        if (share < 0) return;
        MasterySkin skin = MasterySkin.of(HudStyle.current());
        int width = event.getWindow().getGuiScaledWidth(), height = event.getWindow().getGuiScaledHeight();
        float scale = HudLayout.unit(HudElement.MAIN, height) * skin.size() * ZeroConfig.CLIENT.masteryBarSize.get().floatValue();
        float barWidth = skin.frame().guiWidth(), barHeight = TEXT_ROW + skin.frame().guiHeight();
        MasteryPlace place = ZeroConfig.CLIENT.masteryBarPlace.get();
        spot = HudSpot.at(place, barWidth * scale, barHeight * scale, width, height, ((ForgeGui) mc.gui).rightHeight)
                .clearOf(taken(data, width, height), place.top());
        GuiGraphics g = event.getGuiGraphics();
        g.pose().pushPose();
        g.pose().translate(spot.x(), spot.y(), 0);
        g.pose().scale(scale, scale, 1);
        draw(g, data.getCharacter(), skin, barWidth, share);
        g.pose().popPose();
    }

    private static double share(StatsData data) {
        Character c = data.getCharacter();
        FormConfig.FormData form = c.hasActiveForm() ? c.getActiveFormData() : null;
        if (form == null || form.getMaxMastery() == null || form.getMaxMastery() <= 0 || "base".equalsIgnoreCase(c.getActiveForm())) return -1;
        return Math.max(0, Math.min(1, ImpactLookup.mastery(data, c.getActiveFormGroup(), form, false)));
    }

    private static List<HudSpot> taken(StatsData data, int width, int height) {
        List<HudElement> elements = new ArrayList<>(HudLayout.elements(HudStyle.current()));
        elements.removeIf(e -> e == HudElement.PARTY || e.isSkill());
        if (BabaReviveService.isTempReviveActive(data)) elements.add(HudElement.BABA_TIMER);
        List<HudSpot> taken = new ArrayList<>();
        for (HudElement element : elements) {
            HudLayout.Box box = HudLayout.resolve(element, width, height);
            if (box.visible()) taken.add(new HudSpot(box.x(), box.y(), box.width(), box.height()));
        }
        return taken;
    }

    private static void draw(GuiGraphics g, Character c, MasterySkin skin, float width, double share) {
        drawn++;
        shown = share;
        drawText(g, c, skin.slant(), width, share);
        String form = c.getActiveFormGroup() + "." + c.getActiveForm();
        if (!form.equals(barForm)) {
            barForm = form;
            bar = newBar();
        }
        bar.update((float) share, 1);
        HudRender.sprite(g, skin.frame(), 0, TEXT_ROW, width, skin.frame().guiHeight(), WHITE, 1);
        bar.drawFill(g, skin.fill(), skin.shine(), skin.fillX(), TEXT_ROW + skin.fillY(), skin.fill().guiWidth(), skin.fill().guiHeight(),
                BarColor.visible(FirstMoment.color(c.getActiveFormData())), 1);
    }

    private static void drawText(GuiGraphics g, Character c, float left, float right, double share) {
        String percent = (int) Math.floor(share * 100) + "%";
        String name = FirstMoment.formName(c.getRaceName(), c.getActiveFormGroup(), c.getActiveForm(), false).getString();
        float room = right - left - HudRender.dmzWidth(percent, 1) - TEXT_GAP;
        float fit = Math.min(1, room / Math.max(1, HudRender.dmzWidth(name, 1)));
        HudRender.dmzText(g, name, left, TEXT_HEIGHT * (1 - fit), fit, 0, WHITE, 1);
        HudRender.dmzText(g, percent, right, 0, 1, 1, share >= 1 ? MASTERED : WHITE, 1);
    }

    private static HudBar newBar() {
        return new HudBar(HudStatNumberAnimator.StatKind.KI);
    }

    public static int drawn() {
        return drawn;
    }

    public static double shown() {
        return shown;
    }

    public static HudSpot spot() {
        return spot;
    }
}
