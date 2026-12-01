package com.dmzzero.hud;

import java.util.List;

public record HudSpot(float x, float y, float width, float height) {
    static final int HOTBAR_HALF = 91;
    static final float MARGIN = 4;
    static final float GAP = 2;
    private static final int ROW = 8;

    public static HudSpot at(MasteryPlace place, float width, float height, int screenWidth, int screenHeight, int hungerRows) {
        float right = screenWidth - MARGIN - width, bottom = screenHeight - MARGIN - height;
        return switch (place) {
            case BOTTOM_RIGHT -> new HudSpot(right, bottom, width, height);
            case BOTTOM_LEFT -> new HudSpot(MARGIN, bottom, width, height);
            case TOP_RIGHT -> new HudSpot(right, MARGIN, width, height);
            case TOP_LEFT -> new HudSpot(MARGIN, MARGIN, width, height);
            case ABOVE_HUNGER -> new HudSpot(screenWidth / 2f + HOTBAR_HALF - width, screenHeight - hungerRows + ROW - height, width, height);
        };
    }

    public HudSpot clearOf(List<HudSpot> others, boolean down) {
        HudSpot spot = this;
        for (int i = 0; i < others.size(); i++) {
            for (HudSpot other : others) {
                if (spot.overlaps(other)) spot = new HudSpot(x, down ? other.y + other.height + GAP : other.y - GAP - height, width, height);
            }
        }
        return spot;
    }

    boolean overlaps(HudSpot other) {
        return x < other.x + other.width && other.x < x + width && y < other.y + other.height && other.y < y + height;
    }
}
