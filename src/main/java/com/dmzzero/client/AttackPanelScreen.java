package com.dmzzero.client;

import com.dragonminez.client.gui.buttons.TexturedTextButton;
import com.dragonminez.client.gui.character.util.ScaledScreen;
import com.dragonminez.client.render.camera.TechniquePreviewCamera;
import com.dragonminez.client.render.effects.TechniquePreview;
import com.dragonminez.client.util.TextUtil;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

abstract class AttackPanelScreen extends ScaledScreen {
    protected static final int PANEL_W = 141;
    protected static final int PANEL_H = 213;
    protected static final int CENTER = PANEL_W / 2;
    protected static final int BUTTON_W = 74;
    protected static final int BUTTON_H = 20;
    protected static final int BUTTON_GAP = 4;
    protected static final int PLATE_Y = 10;
    private static final ResourceLocation MENU = new ResourceLocation("dragonminez", "textures/gui/menu/menubig.png");
    private static final int MARGIN = 16;
    private static final int LIT_TEXT = 0x06240A;
    private static final int FOCUS = 0xFF7CFDD6;
    private static final float ORBIT = 0.45f;
    private static final float SLIDE = 0.06f;

    protected final Screen parent;
    protected float panelX = -PANEL_W - MARGIN;
    protected int panelY;
    private boolean orbiting;

    protected AttackPanelScreen(Component title, Screen parent) {
        super(title);
        this.parent = parent;
    }

    protected abstract int belowButtons();

    protected abstract void layout();

    protected abstract Component subtitle();

    protected abstract Component plate();

    protected abstract void renderPanel(GuiGraphics g);

    @Override
    protected int getMinGuiHeight() {
        return 300;
    }

    @Override
    protected void init() {
        super.init();
        panelY = Math.max(30, (getUiHeight() - height()) / 2);
    }

    private int height() {
        return PANEL_H + BUTTON_GAP + BUTTON_H + belowButtons();
    }

    protected void startPreview() {
        LocalPlayer player = player();
        if (player == null) return;
        TechniquePreviewCamera.activate(player.getYRot(), TechniquePreview.frameDistance(player), TechniquePreview.frameHeight(player), TechniquePreview.frameLead(player));
    }

    private LocalPlayer player() {
        return minecraft == null ? null : minecraft.player;
    }

    protected static TexturedTextButton button(Component message, Button.OnPress press) {
        return new TexturedTextButton.Builder().size(BUTTON_W, BUTTON_H).texture(ArrowRow.BUTTONS).textureCoords(0, 28, 0, 48).textureSize(BUTTON_W, BUTTON_H)
                .textColors(0xFFFFFF, LIT_TEXT).message(message).onPress(press).build();
    }

    protected void place(ArrowRow row, int y) {
        row.place(panelY + y);
        slideX(row.left(), ArrowRow.LEFT_X, panelX);
        slideX(row.right(), ArrowRow.RIGHT_X, panelX);
    }

    protected void placeButtons(AbstractWidget left, AbstractWidget right) {
        int x = (PANEL_W - BUTTON_W * 2 - BUTTON_GAP) / 2;
        left.setY(panelY + PANEL_H + BUTTON_GAP);
        right.setY(panelY + PANEL_H + BUTTON_GAP);
        slideX(left, x, panelX);
        slideX(right, x + BUTTON_W + BUTTON_GAP, panelX);
    }

    @Override
    public void tick() {
        super.tick();
        LocalPlayer player = player();
        if (player == null) return;
        TechniquePreviewCamera.frame(TechniquePreview.frameDistance(player), TechniquePreview.frameHeight(player), TechniquePreview.frameLead(player));
        TechniquePreview.tick();
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        int x = (int) Math.round(toUiX(mouseX)), y = (int) Math.round(toUiY(mouseY));
        beginUiScale(g);
        panelX += (MARGIN - panelX) * frameEase(SLIDE);
        layout();
        int middle = getUiWidth() / 2;
        TextUtil.drawCenteredStringWithBorder(g, font, ArrowRow.dmzFont(getTitle().copy()), middle, 8, ArrowRow.GOLD);
        TextUtil.drawCenteredStringWithBorder(g, font, subtitle(), middle, 19, ArrowRow.MUTED);
        TextUtil.drawCenteredStringWithBorder(g, font, tr("gui.dragonminez.skills.creator.camera_hint"), middle, getUiHeight() - 14, ArrowRow.MUTED);
        g.pose().pushPose();
        g.pose().translate(panelX, panelY, 0);
        blit(g, MENU, 0, 0, 0, 0, PANEL_W, PANEL_H);
        blit(g, MENU, 17, PLATE_Y, 142, 22, 107, 21);
        TextUtil.drawCenteredStringWithBorder(g, font, plate(), CENTER, PLATE_Y + 6, ArrowRow.GOLD);
        renderPanel(g);
        g.pose().popPose();
        super.render(g, x, y, partialTick);
        renderFocus(g);
        endUiScale(g);
    }

    private void renderFocus(GuiGraphics g) {
        if (!minecraft.getLastInputType().isKeyboard() || !(getFocused() instanceof AbstractWidget widget) || !widget.visible) return;
        g.pose().pushPose();
        g.pose().translate(0, 0, 300);
        g.renderOutline(widget.getX() - 2, widget.getY() - 2, widget.getWidth() + 4, widget.getHeight() + 4, FOCUS);
        g.pose().popPose();
    }

    private boolean overPanel(double uiX, double uiY) {
        double x = uiX - panelX;
        return x >= 0 && x < PANEL_W && uiY >= panelY && uiY < panelY + height();
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (super.mouseClicked(mouseX, mouseY, button)) return true;
        setFocused(null);
        orbiting = !overPanel(toUiX(mouseX), toUiY(mouseY));
        return orbiting;
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (!orbiting) return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
        TechniquePreviewCamera.orbit(dragX * ORBIT, dragY * ORBIT);
        return true;
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        orbiting = false;
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (overPanel(toUiX(mouseX), toUiY(mouseY))) return super.mouseScrolled(mouseX, mouseY, delta);
        TechniquePreviewCamera.zoom(delta);
        return true;
    }

    @Override
    public void onClose() {
        if (minecraft != null) minecraft.setScreen(parent);
    }

    @Override
    public void removed() {
        TechniquePreview.hide();
        TechniquePreviewCamera.deactivate();
        super.removed();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
