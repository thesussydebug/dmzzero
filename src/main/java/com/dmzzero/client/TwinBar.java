package com.dmzzero.client;

import com.dmzzero.twin.TwinMath;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

final class TwinBar {
    enum Look { ART, PLATE, GLASS }

    private static final int BELOW = 56;
    private static final int PLATE_BELOW = 50;
    private static final int GLASS_BELOW = 51;
    private static final int ABOVE = 111;
    private static final int ROWS_THAT_FIT = 49;

    private static final ResourceLocation ART = new ResourceLocation("dragonminez", "textures/gui/hud/kicharge_hud.png");
    private static final int SHEET = 256;
    private static final int FRAME_WIDTH = 145;
    private static final int FILL_WIDTH = 148;
    private static final int ART_HEIGHT = 14;
    private static final float ART_SCALE = 1.125f;
    private static final int HALF_BRIGHT = 0x7F7F7F;
    private static final int DARK_RED = 0x8C0000;

    private static final int PLATE_MARGIN = 14;
    private static final int PLATE_MARGIN_ABOVE = 6;
    private static final int PLATE_WIDTH = 186;
    private static final int PLATE_HEIGHT = 9;
    private static final int PLATE_LEAN = 5;
    private static final int PLATE_EDGE = 2;
    private static final int TRACK_WIDTH = 165;
    private static final int OPAQUE = 0xFF000000;
    private static final int RGB = 0xFFFFFF;
    private static final int PLATE_BACK = 0xF0100C0E;
    private static final int PLATE_TRACK = 0xFF2A2426;
    private static final int PLATE_GOLD = 0xFFF0BE48;
    private static final int PLATE_SPARK = 0xFFFEECB2;
    private static final int GLASS_MARGIN = 8;
    private static final int GLASS_CUT = 2;
    private static final int GLASS_BACK = 0xDC14161B;
    private static final int GLASS_FRAME = 0xA0000000;

    private TwinBar() {
    }

    static void draw(GuiGraphics graphics, Look look, int rows, int color, float percent) {
        int width = graphics.guiWidth(), bottom = graphics.guiHeight(), track = (width - TRACK_WIDTH) / 2;
        boolean fits = rows <= ROWS_THAT_FIT;
        switch (look) {
            case ART -> drawArt(graphics, (width - Math.round(FILL_WIDTH * ART_SCALE)) / 2, bottom - (fits ? BELOW : ABOVE), color, percent);
            case PLATE -> drawPlate(graphics, track, track - (fits ? PLATE_MARGIN : PLATE_MARGIN_ABOVE), bottom - (fits ? PLATE_BELOW : ABOVE), color, percent);
            case GLASS -> drawGlass(graphics, track, bottom - (fits ? GLASS_BELOW : ABOVE), color, percent);
        }
    }

    private static void drawArt(GuiGraphics graphics, int x, int y, int color, float percent) {
        PoseStack pose = graphics.pose();
        pose.pushPose();
        pose.translate(x, y, 0f);
        pose.scale(ART_SCALE, ART_SCALE, 1f);
        RenderSystem.enableBlend();
        graphics.blit(ART, 0, 0, 0f, 0f, FRAME_WIDTH, ART_HEIGHT, SHEET, SHEET);
        fillArt(graphics, color, TwinMath.fill(percent, 0f, TwinMath.FULL));
        fillArt(graphics, color >> 1 & HALF_BRIGHT, TwinMath.fill(percent, TwinMath.FULL, TwinMath.OVERCHARGED));
        fillArt(graphics, DARK_RED, TwinMath.fill(percent, TwinMath.OVERCHARGED, TwinMath.MOST));
        graphics.setColor(1f, 1f, 1f, 1f);
        pose.popPose();
    }

    private static void fillArt(GuiGraphics graphics, int rgb, float filled) {
        int width = Math.round(FILL_WIDTH * filled);
        if (width == 0) return;
        graphics.setColor((rgb >> 16 & 0xFF) / 255f, (rgb >> 8 & 0xFF) / 255f, (rgb & 0xFF) / 255f, 1f);
        graphics.blit(ART, 0, 0, 0f, ART_HEIGHT, width, ART_HEIGHT, SHEET, SHEET);
    }

    private static void drawPlate(GuiGraphics graphics, int track, int x, int y, int color, float percent) {
        for (int row = 0; row < PLATE_HEIGHT; row++) {
            int left = x + (PLATE_HEIGHT - 1 - row) / PLATE_LEAN;
            strip(graphics, left, y + row, PLATE_WIDTH, PLATE_BACK);
            strip(graphics, left, y + row, PLATE_EDGE, OPAQUE | color);
        }
        fillTrack(graphics, track, y, color, percent);
    }

    private static void drawGlass(GuiGraphics graphics, int track, int y, int color, float percent) {
        int x = track - GLASS_MARGIN, width = TRACK_WIDTH + 2 * GLASS_MARGIN, frame = GLASS_FRAME | color & RGB;
        for (int row = 0; row < PLATE_HEIGHT; row++) {
            int edge = Math.min(row, PLATE_HEIGHT - 1 - row), cut = Math.max(0, GLASS_CUT - edge), line = edge == 0 ? width - 2 * cut : 1;
            strip(graphics, x + cut, y + row, width - 2 * cut, GLASS_BACK);
            strip(graphics, x + cut, y + row, line, frame);
            if (edge > 0) strip(graphics, x + width - cut - 1, y + row, line, frame);
            if (edge >= GLASS_CUT) strip(graphics, x + 1, y + row, PLATE_EDGE, OPAQUE | color);
        }
        fillTrack(graphics, track, y, color, percent);
    }

    private static void fillTrack(GuiGraphics graphics, int x, int y, int color, float percent) {
        int charged = Math.round(TRACK_WIDTH * TwinMath.fill(percent, 0f, TwinMath.FULL)), over = Math.round(TRACK_WIDTH * TwinMath.fill(percent, TwinMath.FULL, TwinMath.OVERCHARGED));
        for (int row = y + PLATE_EDGE; row < y + PLATE_HEIGHT - PLATE_EDGE; row++) {
            strip(graphics, x, row, TRACK_WIDTH, PLATE_TRACK);
            strip(graphics, x, row, charged, OPAQUE | color);
            strip(graphics, x, row, over, PLATE_GOLD);
            if (over > 0 && over < TRACK_WIDTH) strip(graphics, x + over, row, 1, PLATE_SPARK);
        }
    }

    private static void strip(GuiGraphics graphics, int x, int y, int width, int argb) {
        if (width > 0) graphics.fill(x, y, x + width, y + 1, argb);
    }
}
