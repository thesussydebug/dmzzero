package com.dmzzero.client;

import com.dmzzero.DMZZero;
import com.dmzzero.ZeroConfig;
import com.dmzzero.chamber.ChamberDepths;
import com.dmzzero.chamber.ClientChamber;
import com.dmzzero.chamber.TimeLimit;
import com.dragonminez.client.util.TextUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

// the top of the screen in the time chamber: what the depth multiplies tp by, and under it the time you have left
@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID, value = Dist.CLIENT)
public final class ChamberClient {
    private static Component lastLine = Component.empty();
    private static final int TOP = 4;
    private static final int LINE = 11;
    // twelve, six and one in-game hours left: white, yellow, gold, then red
    private static final int[] CLOCK = {0xFFFFFF, 0xFFFF55, 0xFFAA00, 0xFF5555};
    private static int drawn;
    private static Component lastClock = Component.empty();

    private ChamberClient() {
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        // winded players can't sprint; the server slows them, this stops the run itself
        if (mc.player != null && ClientChamber.winded() && mc.player.isSprinting()) mc.player.setSprinting(false);
    }

    @SubscribeEvent
    public static void onRenderGui(RenderGuiEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) return;
        GuiGraphics g = event.getGuiGraphics();
        int x = event.getWindow().getGuiScaledWidth() / 2;
        int lineY = TOP;
        if (ClientChamber.active() && ZeroConfig.CLIENT.chamberReadout.get()) {
            lastLine = line();
            if (!lastLine.getString().isEmpty()) {
                drawn++;
                TextSize.around(g, x, TOP, () -> TextUtil.drawCenteredStringWithBorder(g, mc.font, lastLine, x, TOP, 0xFFFFFF));
                lineY += Math.round(LINE * TextSize.scale());
            }
        }
        long left = ClientChamber.left();
        lastClock = left == TimeLimit.NO_LIMIT || !ZeroConfig.CLIENT.chamberClock.get() ? Component.empty() : clock(left);
        int clockY = lineY;
        int clockColor = CLOCK[TimeLimit.urgency(left)];
        // bordered, as the chamber is white all round
        if (!lastClock.getString().isEmpty()) {
            TextSize.around(g, x, clockY, () -> TextUtil.drawCenteredStringWithBorder(g, mc.font, lastClock, x, clockY, clockColor));
        }
    }

    // in-game days, hours and minutes, like everything else the chamber says about time
    static Component clock(long left) {
        long[] t = TimeLimit.clock(left);
        if (t[0] > 0) return Component.translatableWithFallback("gui.dmzzero.chamber.clock_days", "%sd %sh %sm left", t[0], t[1], t[2]);
        if (t[1] > 0) return Component.translatableWithFallback("gui.dmzzero.chamber.clock_hours", "%sh %sm left", t[1], t[2]);
        return Component.translatableWithFallback("gui.dmzzero.chamber.clock_minutes", "%sm left", t[2]);
    }

    // just the depth's tp multiplier; nothing by the house, where it pays no more than dmz does
    static Component line() {
        double tp = ClientChamber.tpMultiplier();
        if (tp <= 1.0) return Component.empty();
        return Component.literal("TP ×" + ChamberDepths.times(tp)).withStyle(ChatFormatting.GREEN);
    }

    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        ClientChamber.clear();
    }

    public static String lastClock() {
        return lastClock.getString();
    }

    public static String lastLine() {
        return lastLine.getString();
    }

    public static int drawn() {
        return drawn;
    }
}
