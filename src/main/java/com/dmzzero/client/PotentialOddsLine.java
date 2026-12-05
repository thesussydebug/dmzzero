package com.dmzzero.client;

import com.dmzzero.DMZZero;
import com.dmzzero.ZeroConfig;
import com.dmzzero.mixin.client.CharacterCustomizationAccess;
import com.dmzzero.mixin.client.RaceSelectionAccess;
import com.dmzzero.mixin.client.ScaledScreenAccess;
import com.dmzzero.network.ZeroNetwork;
import com.dmzzero.potential.Potential;
import com.dragonminez.client.gui.character.CharacterCustomizationScreen;
import com.dragonminez.client.gui.character.RaceSelectionScreen;
import com.dragonminez.client.util.TextUtil;
import com.dragonminez.common.stats.StatsCapability;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.stats.StatsProvider;
import com.dragonminez.common.stats.character.Character;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;

import java.util.StringJoiner;

@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID, value = Dist.CLIENT)
public final class PotentialOddsLine {
    private static final ResourceLocation DMZ_FONT = new ResourceLocation("dragonminez", "smooth");
    private static final int MARGIN = 8;
    private static final int BODY = 0xCCCCCC;
    private static String drawn;

    private PotentialOddsLine() {
    }

    @SubscribeEvent
    public static void onRender(ScreenEvent.Render.Post event) {
        drawn = null;
        Character character = beingMade(event.getScreen());
        if (character == null || !shown()) return;
        ScaledScreenAccess ui = (ScaledScreenAccess) event.getScreen();
        GuiGraphics g = event.getGuiGraphics();
        g.pose().pushPose();
        g.pose().scale(ui.dmzzero$uiScale(), ui.dmzzero$uiScale(), 1);
        Component line = line(character.getRaceName(), character.getCharacterClass());
        TextUtil.drawStringWithBorder(g, Minecraft.getInstance().font, line, MARGIN, ui.dmzzero$uiHeight() - MARGIN - 9, BODY);
        g.pose().popPose();
        drawn = line.getString();
    }

    static String drawn() {
        return drawn;
    }

    private static Character beingMade(Screen screen) {
        if (screen instanceof RaceSelectionScreen race) return ((RaceSelectionAccess) race).dmzzero$character();
        if (screen instanceof CharacterCustomizationScreen custom && !created()) return ((CharacterCustomizationAccess) custom).dmzzero$character();
        return null;
    }

    private static boolean created() {
        Minecraft mc = Minecraft.getInstance();
        StatsData data = mc.player == null ? null : StatsProvider.get(StatsCapability.INSTANCE, mc.player).orElse(null);
        return data != null && data.getStatus().isHasCreatedCharacter();
    }

    public static Component line(String race, String characterClass) {
        double[] percents = Potential.percents(Potential.chancesFor(race, characterClass));
        StringJoiner odds = new StringJoiner(" · ");
        for (int p = Potential.MIN; p <= Potential.MAX; p++) odds.add(p + " " + Potential.percentText(percents[p - Potential.MIN]));
        Component values = Component.literal(odds.toString()).withStyle(Style.EMPTY.withColor(BODY));
        return Component.translatableWithFallback("gui.dmzzero.potential.odds", "Potential odds: %s", values)
                .withStyle(Style.EMPTY.withFont(DMZ_FONT).withColor(ChatFormatting.GOLD));
    }

    public static boolean shown() {
        ClientPacketListener connection = Minecraft.getInstance().getConnection();
        if (!ZeroConfig.CLIENT.potentialOdds.get() || connection == null || !ZeroNetwork.CHANNEL.isRemotePresent(connection.getConnection())) return false;
        return !(ModList.get().isLoaded("dmzultra") && ZeroConfig.read(ZeroConfig.SERVER.useUltraPotential, false));
    }
}
