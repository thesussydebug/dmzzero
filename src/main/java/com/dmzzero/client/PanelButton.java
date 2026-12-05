package com.dmzzero.client;

import com.dragonminez.client.util.PanelSkin;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

// dmz's button, with a focus outline and text that can be read on its hovered color too
final class PanelButton extends Button {
    private static final int WHITE = 0xFFFFFF;
    private static final int OFF_TEXT = 0x8C8C8C;
    // on dmz's light green hovered button, where white can't be read
    private static final int LIT_TEXT = 0x06240A;
    private static final int FOCUS = 0xE0FFD700;

    PanelButton(int x, int y, int w, int h, Component text, OnPress press, Component narration) {
        super(x, y, w, h, text, press, plain -> Component.translatable("gui.narrate.button", narration));
    }

    @Override
    protected void renderWidget(GuiGraphics g, int mx, int my, float partial) {
        boolean lit = active && isHoveredOrFocused();
        (lit ? PanelSkin.BUTTON_HOVER : PanelSkin.BUTTON).draw(g, getX(), getY(), getWidth(), getHeight());
        if (isFocused()) g.renderOutline(getX() - 1, getY() - 1, getWidth() + 2, getHeight() + 2, FOCUS);
        var font = Minecraft.getInstance().font;
        g.drawString(font, getMessage(), getX() + (getWidth() - font.width(getMessage())) / 2, getY() + (getHeight() - 8) / 2,
                lit ? LIT_TEXT : active ? WHITE : OFF_TEXT, false);
    }
}
