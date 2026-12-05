package com.dmzzero.client;

import com.dmzzero.ZeroConfig;
import net.minecraft.client.gui.GuiGraphics;

public final class TextSize {
    private TextSize() {
    }

    public static float scale() {
        return ZeroConfig.CLIENT.textSize.get().floatValue();
    }

    public static void around(GuiGraphics g, float x, float y, Runnable draw) {
        float s = scale();
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(s, s, 1f);
        g.pose().translate(-x, -y, 0);
        draw.run();
        g.pose().popPose();
    }
}
