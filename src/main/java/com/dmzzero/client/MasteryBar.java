package com.dmzzero.client;

import com.dmzzero.DMZZero;
import com.dmzzero.ZeroConfig;
import com.dmzzero.hud.BarColor;
import com.dmzzero.hud.HudSpot;
import com.dmzzero.impact.FirstMoment;
import com.dmzzero.impact.ImpactLookup;
import com.dragonminez.client.gui.hud.HudBar;
import com.dragonminez.client.gui.hud.HudStatNumberAnimator;
import com.dragonminez.client.gui.hud.HudStyle;
import com.dragonminez.common.config.FormConfig;
import com.dragonminez.common.stats.StatsCapability;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.stats.StatsProvider;
import com.dragonminez.common.stats.character.Character;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID, value = Dist.CLIENT)
public final class MasteryBar {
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
        spot = null;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui || mc.player.isSpectator() || !ZeroConfig.CLIENT.masteryBar.get()) return;
        StatsData data = StatsProvider.get(StatsCapability.INSTANCE, mc.player).orElse(null);
        double share = data == null ? -1 : share(data);
        if (share < 0) return;
        MasterySkin skin = MasterySkin.of(HudStyle.current());
        int width = event.getWindow().getGuiScaledWidth(), height = event.getWindow().getGuiScaledHeight();
        float scale = HudRow.scale(skin, height, ZeroConfig.CLIENT.masteryBarSize.get());
        spot = HudRow.place(ZeroConfig.CLIENT.masteryBarPlace.get(), skin, scale, width, height, HudRow.taken(data, width, height));
        draw(event.getGuiGraphics(), data.getCharacter(), skin, scale, share);
    }

    private static double share(StatsData data) {
        Character c = data.getCharacter();
        FormConfig.FormData form = c.hasActiveForm() ? c.getActiveFormData() : null;
        if (form == null || form.getMaxMastery() == null || form.getMaxMastery() <= 0 || "base".equalsIgnoreCase(c.getActiveForm())) return -1;
        return Math.max(0, Math.min(1, ImpactLookup.mastery(data, c.getActiveFormGroup(), form, false)));
    }

    private static void draw(GuiGraphics g, Character c, MasterySkin skin, float scale, double share) {
        drawn++;
        shown = share;
        String form = c.getActiveFormGroup() + "." + c.getActiveForm();
        if (!form.equals(barForm)) {
            barForm = form;
            bar = newBar();
        }
        String name = FirstMoment.formName(c.getRaceName(), c.getActiveFormGroup(), c.getActiveForm(), false).getString();
        String percent = (int) Math.floor(share * 100) + "%";
        HudRow.draw(g, spot, scale, skin, bar, name, percent, share >= 1 ? MASTERED : HudRow.WHITE, (float) share,
                BarColor.visible(FirstMoment.color(c.getActiveFormData())));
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
