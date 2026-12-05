package com.dmzzero.client;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;

public final class SparkingPartyRow {
    private static final String LAST_STAT = "gui.dragonminez.character_stats.ene";
    private static float labelX;
    private static float previousY;
    private static float pitch;
    private static boolean lastRow;

    private SparkingPartyRow() {
    }

    public static void label(Component text, float x, float y) {
        lastRow = text.getContents() instanceof TranslatableContents t && LAST_STAT.equals(t.getKey());
        if (lastRow) {
            labelX = x;
            pitch = y - previousY;
        }
        previousY = y;
    }

    public static void value(GuiGraphics g, Font font, Component value, float x, float y) {
        if (!lastRow) return;
        lastRow = false;
        PartyPotentials.drawRow(g, font, labelX, x + font.width(value), y + pitch);
    }
}
