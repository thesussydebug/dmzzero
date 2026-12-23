package com.dmzzero.client;

import com.dmzzero.DMZZero;
import com.dmzzero.compat.DmzUltra;
import com.dmzzero.twin.TwinMath;
import com.dragonminez.client.util.TextUtil;
import com.dragonminez.common.stats.StatsData;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID, value = Dist.CLIENT)
public final class TwinHud {
    private static final Style DMZ_STYLE = Style.EMPTY.withFont(new ResourceLocation("dragonminez", "smooth"));
    private static final ResourceLocation DMZ_BAR = new ResourceLocation("dragonminez", "technique_charge_hud");
    private static final int NOTE_RISE = 123;
    private static final int USUAL_ROWS = 49;
    private static final int NOTE_TICKS = 50;
    private static final int NOTE_COLOR = 0xFFFF6B6B;
    private static boolean joined;
    private static int color;
    private static int percent;
    private static float filled;
    private static boolean dmzBar;
    private static boolean glass;
    private static TwinBar.Look look = TwinBar.Look.ART;
    private static int rows = USUAL_ROWS;
    private static Component note;
    private static int noteTicks;

    private TwinHud() {
    }

    public static void show(int rgb, int charged) {
        if (charged < 0) {
            joined = false;
            return;
        }
        if (!joined) {
            filled = 0f;
            glass = DmzUltra.drawsGlass();
        }
        joined = true;
        color = rgb;
        percent = charged;
    }

    public static void note(Component refusal) {
        note = refusal.copy().withStyle(DMZ_STYLE);
        noteTicks = NOTE_TICKS;
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (noteTicks > 0) noteTicks--;
        if (!joined) return;
        StatsData stats = KiBlastKeys.stats();
        if (stats == null || !stats.getTechniques().isTechniqueCharging()) joined = false;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
    public static void onOverlay(RenderGuiOverlayEvent.Pre event) {
        if (!joined || !event.getOverlay().id().equals(DMZ_BAR) || Minecraft.getInstance().options.hideGui) return;
        filled = TwinMath.glide(filled, percent);
        TwinBar.draw(event.getGuiGraphics(), look, rows, color, filled);
    }

    @SubscribeEvent
    public static void onOverlayDrawn(RenderGuiOverlayEvent.Post event) {
        if (event.getOverlay().id().equals(DMZ_BAR)) dmzBar = true;
    }

    @SubscribeEvent
    public static void onRenderGui(RenderGuiEvent.Post event) {
        look = dmzBar ? TwinBar.Look.ART : glass ? TwinBar.Look.GLASS : TwinBar.Look.PLATE;
        dmzBar = false;
        Minecraft mc = Minecraft.getInstance();
        rows = rows(mc);
        if (noteTicks == 0 || mc.options.hideGui) return;
        TextUtil.drawCenteredStringWithBorder(event.getGuiGraphics(), mc.font, note,
                event.getWindow().getGuiScaledWidth() / 2, event.getWindow().getGuiScaledHeight() - NOTE_RISE, NOTE_COLOR);
    }

    private static int rows(Minecraft mc) {
        return mc.gui instanceof ForgeGui gui ? Math.max(gui.leftHeight, gui.rightHeight) : USUAL_ROWS;
    }

    static String noted() {
        return noteTicks > 0 ? note.getString() : "";
    }

    static int shown() {
        return joined ? percent : -1;
    }
}
