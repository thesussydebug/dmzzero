package com.dmzzero.client;

import com.dragonminez.client.util.TextUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;

import java.util.function.BooleanSupplier;
import java.util.function.IntSupplier;

final class BlastSwatch extends AbstractButton {
    private static final int SIZE = 14;
    private static final int LABEL_X = 18;
    private static final int LABEL_Y = 3;
    private static final int WIDTH = 50;
    private static final int FRAME = 1;
    private static final int SELECTED_FRAME = 2;
    private static final int BLACK = 0xFF000000;
    private static final int WHITE = 0xFFFFFFFF;
    private static final int MUTED = 0xFFCCCCCC;
    private static final int SELECTED = 0xFF7CFDD6;

    private final IntSupplier color;
    private final BooleanSupplier selected;
    private final Runnable press;

    BlastSwatch(Component label, IntSupplier color, BooleanSupplier selected, Runnable press) {
        super(0, 0, WIDTH, SIZE, label);
        this.color = color;
        this.selected = selected;
        this.press = press;
    }

    @Override
    public void onPress() {
        press.run();
    }

    @Override
    protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        boolean picked = selected.getAsBoolean();
        int tone = picked ? SELECTED : active && isHovered() ? WHITE : MUTED;
        int frame = picked ? SELECTED_FRAME : FRAME;
        g.fill(getX() - frame, getY() - frame, getX() + SIZE + frame, getY() + SIZE + frame, active ? tone : BLACK);
        g.fill(getX(), getY(), getX() + SIZE, getY() + SIZE, BLACK | color.getAsInt());
        TextUtil.drawStringWithBorder(g, Minecraft.getInstance().font, getMessage(), getX() + LABEL_X, getY() + LABEL_Y, tone);
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        defaultButtonNarrationText(output);
    }
}
