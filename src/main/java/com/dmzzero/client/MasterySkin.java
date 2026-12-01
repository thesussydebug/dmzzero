package com.dmzzero.client;

import com.dragonminez.client.gui.hud.HudSprites;
import com.dragonminez.client.gui.hud.HudStyle;

record MasterySkin(HudSprites.Sprite frame, HudSprites.Sprite fill, HudSprites.Sprite shine, float fillX, float fillY,
                   float slant, float size) {
    private static final MasterySkin XENOVERSE = new MasterySkin(HudSprites.XENOVERSE.kiFrame(), HudSprites.XENOVERSE.kiFill(), null, 1, 2, 5, 1);
    private static final MasterySkin COMPACT = new MasterySkin(HudSprites.COMPACT.kiFrame(), HudSprites.COMPACT.kiFill(), null, 10, 3, 0, 1.2f);
    private static final MasterySkin MODERN = bar(HudSprites.DEFAULT_HP_SOLO, 0.8f);
    private static final MasterySkin VANILLA = bar(HudSprites.MINECRAFT_RELEASE, 1);

    static MasterySkin of(HudStyle style) {
        return switch (style) {
            case XENOVERSE -> XENOVERSE;
            case COMPACT -> COMPACT;
            case MODERN -> MODERN;
            case VANILLA -> VANILLA;
        };
    }

    private static MasterySkin bar(HudSprites.BarSkin skin, float size) {
        return new MasterySkin(skin.frame(), skin.fill(), skin.shine(), skin.border(), skin.border(), 0, size);
    }
}
