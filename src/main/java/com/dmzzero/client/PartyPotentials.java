package com.dmzzero.client;

import com.dmzzero.DMZZero;
import com.dmzzero.ZeroConfig;
import com.dmzzero.network.PartyPotentialC2S;
import com.dmzzero.network.ZeroNetwork;
import com.dmzzero.potential.ClientPotential;
import com.dmzzero.potential.Potential;
import com.dragonminez.client.util.TextUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID, value = Dist.CLIENT)
public final class PartyPotentials {
    private static final ResourceLocation DMZ_FONT = new ResourceLocation("dragonminez", "smooth");
    private static final int ASK_EVERY = 40;
    private static final int LABEL_X = 20;
    private static final int VALUE_X = 65;
    private static final int GAP = 4;
    private static final int ROW_Y = 33;
    private static final int LABEL = 14155509;
    private static final int WHITE = 0xFFFFFF;
    private static final int SPARKING_LABEL = -2681806;
    private static final int SPARKING_VALUE = -10325;
    private static final int SHOWN_TICKS = 2;
    private static final Map<UUID, Integer> KNOWN = new HashMap<>();
    private static UUID showing;
    private static int ticks;
    private static long clientTicks;
    private static long shownAt = -SHOWN_TICKS - 1;
    private static int drawn;

    private PartyPotentials() {
    }

    public static void receive(Map<UUID, Integer> potentials) {
        KNOWN.clear();
        KNOWN.putAll(potentials);
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        clientTicks++;
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen == null || clientTicks - shownAt > SHOWN_TICKS || !ZeroConfig.CLIENT.partyPotential.get() || !reachable(mc)) {
            ticks = 0;
            return;
        }
        if (ticks++ % ASK_EVERY == 0) ZeroNetwork.CHANNEL.sendToServer(new PartyPotentialC2S());
    }

    private static boolean reachable(Minecraft mc) {
        return mc.getConnection() != null && ZeroNetwork.CHANNEL.isRemotePresent(mc.getConnection().getConnection());
    }

    public static void showing(UUID member) {
        showing = member;
        if (member != null) shownAt = clientTicks;
    }

    private static int shownPotential() {
        if (showing == null || !ZeroConfig.CLIENT.partyPotential.get()) return 0;
        int potential = potentialOf(showing);
        return Potential.isValid(potential) ? potential : 0;
    }

    public static void draw(GuiGraphics g, int x, int y) {
        int potential = shownPotential();
        if (potential == 0) return;
        var font = Minecraft.getInstance().font;
        Component label = Component.translatableWithFallback("gui.dmzzero.party.potential", "Potential")
                .withStyle(Style.EMPTY.withFont(DMZ_FONT).withBold(true));
        TextUtil.drawStringWithBorder(g, font, label, x + LABEL_X, y + ROW_Y, LABEL);
        int valueX = Math.max(VALUE_X, LABEL_X + font.width(label) + GAP);
        TextUtil.drawStringWithBorder(g, font, Component.literal(String.valueOf(potential)).withStyle(Style.EMPTY.withFont(DMZ_FONT)), x + valueX, y + ROW_Y, WHITE);
        drawn = potential;
    }

    public static void drawRow(GuiGraphics g, Font font, float labelX, float valueRight, float y) {
        int potential = shownPotential();
        if (potential == 0) return;
        Component label = Component.translatableWithFallback("gui.dmzzero.party.potential", "Potential").withStyle(Style.EMPTY.withFont(DMZ_FONT));
        Component value = Component.literal(String.valueOf(potential)).withStyle(Style.EMPTY.withFont(DMZ_FONT));
        g.pose().pushPose();
        g.pose().translate(labelX, y, 0f);
        TextUtil.drawStringWithBorder(g, font, label, 0, 0, SPARKING_LABEL);
        g.pose().popPose();
        g.pose().pushPose();
        g.pose().translate(valueRight - font.width(value), y, 0f);
        g.drawString(font, value, 0, 0, SPARKING_VALUE, false);
        g.pose().popPose();
        drawn = potential;
    }

    static int potentialOf(UUID member) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && member.equals(mc.player.getUUID())) return ClientPotential.get();
        return KNOWN.getOrDefault(member, 0);
    }

    static int drawn() {
        return drawn;
    }

    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        KNOWN.clear();
        showing = null;
    }
}
