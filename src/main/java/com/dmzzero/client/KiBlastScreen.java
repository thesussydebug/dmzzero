package com.dmzzero.client;

import com.dmzzero.ZeroConfig;
import com.dmzzero.blast.BlastAttack;
import com.dmzzero.blast.BlastColor;
import com.dmzzero.blast.BlastHold;
import com.dmzzero.blast.BlastStyle;
import com.dmzzero.blast.BlastTap;
import com.dmzzero.settings.ConfigFiles;
import com.dmzzero.settings.SettingsEdits;
import com.dragonminez.client.gui.buttons.CustomTextureButton;
import com.dragonminez.client.gui.buttons.TexturedTextButton;
import com.dragonminez.client.gui.character.util.ScaledScreen;
import com.dragonminez.client.render.camera.TechniquePreviewCamera;
import com.dragonminez.client.render.effects.TechniquePreview;
import com.dragonminez.client.util.ColorUtils;
import com.dragonminez.client.util.KeyBinds;
import com.dragonminez.client.util.TextUtil;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.stats.techniques.KiAttackData;
import com.dragonminez.common.stats.techniques.TechniqueData;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;

import java.util.List;

public final class KiBlastScreen extends ScaledScreen {
    private static final ResourceLocation MENU = new ResourceLocation("dragonminez", "textures/gui/menu/menubig.png");
    private static final ResourceLocation BUTTONS = new ResourceLocation("dragonminez", "textures/gui/buttons/characterbuttons.png");
    private static final int PANEL_W = 141;
    private static final int PANEL_H = 213;
    private static final int CENTER = PANEL_W / 2;
    private static final int MARGIN = 16;
    private static final int PLATE_Y = 10;
    private static final int TAP_Y = 34;
    private static final int HOLD_Y = 63;
    private static final int COLOR_Y = 92;
    private static final int VALUE = 11;
    private static final int NOTE = 19;
    private static final int SWATCH_Y = 116;
    private static final int PICKER_Y = 137;
    private static final int INSIDE_X = 14;
    private static final int EDGE_X = 78;
    private static final int ARROW_LEFT_X = 10;
    private static final int ARROW_RIGHT_X = 121;
    private static final int VALUE_W = 92;
    private static final int BUTTON_W = 74;
    private static final int BUTTON_H = 20;
    private static final int BUTTON_GAP = 4;
    private static final int FORM_Y = PANEL_H + BUTTON_GAP + BUTTON_H + 8;
    private static final float SMALLEST_TEXT = 0.7f;
    private static final float NOTE_TEXT = 0.8f;
    private static final float ORBIT = 0.45f;
    private static final float SLIDE = 0.06f;
    private static final float EDGE_SHADE = 0.85f;
    private static final float BLAST_SIZE = 0.5f;
    private static final float BLAST_SPEED = 1.5f;
    private static final float CHARGED_SIZE = 3f;
    private static final int GOLD = 0xFFFFD700;
    private static final int WHITE = 0xFFFFFFFF;
    private static final int MUTED = 0xFFCCCCCC;
    private static final int FOCUS = 0xFF7CFDD6;
    private static final int LIT_TEXT = 0x06240A;

    private final Screen parent;
    private final SettingsEdits edits = SettingsEdits.of(ZeroConfig.CLIENT_SPEC, ConfigFiles.CLIENT);
    private final String form = KiBlastForms.currentForm();
    private final List<Scope> scopes = form != null ? List.of(Scope.FORM, Scope.EVERY, Scope.MAIN)
            : KiBlastForms.hasAny() ? List.of(Scope.MAIN, Scope.EVERY) : List.of();
    private Scope scope = form != null && KiBlastForms.of(form).isPresent() ? Scope.FORM : Scope.MAIN;
    private final int auraInside = auraColor();
    private final int auraEdge = ColorUtils.darkenColor(auraInside, EDGE_SHADE) & 0xFFFFFF;
    private BlastTap tap;
    private BlastHold hold;
    private boolean own;
    private int inside;
    private int edge;
    private boolean editingEdge;
    private BlastAttack shown;
    private float panelX = -PANEL_W - MARGIN;
    private int panelY;
    private boolean orbiting;
    private Row tapRow;
    private Row holdRow;
    private Row colorRow;
    private Row formRow;
    private BlastSwatch insideSwatch;
    private BlastSwatch edgeSwatch;
    private BlastColorPicker picker;
    private TexturedTextButton cancel;
    private TexturedTextButton save;

    public KiBlastScreen(Screen parent) {
        super(title());
        this.parent = parent;
        load(scope == Scope.FORM ? KiBlastForms.of(form).orElseGet(KiBlastForms::main) : KiBlastForms.main());
    }

    private enum Scope {
        FORM, MAIN, EVERY
    }

    private void load(BlastStyle style) {
        tap = style.tap();
        hold = style.hold();
        own = style.ownColors();
        inside = BlastColor.or(style.inside(), auraInside);
        edge = BlastColor.or(style.edge(), auraEdge);
        shown = tap;
    }

    private BlastStyle style() {
        return new BlastStyle(tap, hold, own, BlastColor.hex(inside), BlastColor.hex(edge));
    }

    private record Row(CustomTextureButton left, CustomTextureButton right, int y) {
    }

    @Override
    protected int getMinGuiHeight() {
        return 300;
    }

    @Override
    protected void init() {
        super.init();
        panelY = Math.max(30, (getUiHeight() - PANEL_H - BUTTON_GAP - BUTTON_H - formHeight()) / 2);
        tapRow = row(TAP_Y, text("tap", "Tap"), this::changeTap);
        holdRow = row(HOLD_Y, text("hold", "Hold"), this::changeHold);
        colorRow = row(COLOR_Y, text("color", "Color"), direction -> changeOwn());
        formRow = scopes.isEmpty() ? null : row(FORM_Y, text("style", "Style for"), this::changeScope);
        insideSwatch = addRenderableWidget(new BlastSwatch(text("inside", "Inside"), () -> own ? inside : auraInside, () -> own && !editingEdge, () -> edit(false)));
        edgeSwatch = addRenderableWidget(new BlastSwatch(text("edge", "Edge"), () -> own ? edge : auraEdge, () -> own && editingEdge, () -> edit(true)));
        picker = new BlastColorPicker(font, this::pickColor);
        picker.widgets().forEach(this::addRenderableWidget);
        cancel = addRenderableWidget(button(tr("gui.dragonminez.hair_editor.cancel"), b -> onClose()));
        save = addRenderableWidget(button(tr("gui.dragonminez.hair_editor.save"), b -> saveAndClose()));
        edit(editingEdge);
        showOwn();
        layout();
        preview();
        LocalPlayer player = minecraft == null ? null : minecraft.player;
        if (player != null) {
            TechniquePreviewCamera.activate(player.getYRot(), TechniquePreview.frameDistance(player), TechniquePreview.frameHeight(player), TechniquePreview.frameLead(player));
        }
    }

    private interface Change {
        void by(int direction);
    }

    private Row row(int y, Component label, Change change) {
        return new Row(addRenderableWidget(arrow(true, label, change)), addRenderableWidget(arrow(false, label, change)), y);
    }

    private static CustomTextureButton arrow(boolean left, Component label, Change change) {
        Component message = left ? Component.translatableWithFallback("gui.dmzzero.blast.previous", "%s, previous", label)
                : Component.translatableWithFallback("gui.dmzzero.blast.next", "%s, next", label);
        int u = left ? 32 : 20;
        return new CustomTextureButton.Builder().size(10, 15).texture(BUTTONS).textureCoords(u, 0, u, 14).textureSize(8, 14)
                .message(message).onPress(b -> change.by(left ? -1 : 1)).build();
    }

    private static TexturedTextButton button(Component message, Button.OnPress press) {
        return new TexturedTextButton.Builder().size(BUTTON_W, BUTTON_H).texture(BUTTONS).textureCoords(0, 28, 0, 48).textureSize(BUTTON_W, BUTTON_H)
                .textColors(0xFFFFFF, LIT_TEXT).message(message).onPress(press).build();
    }

    private int formHeight() {
        return scopes.isEmpty() ? 0 : FORM_Y + NOTE + VALUE - PANEL_H;
    }

    private void layout() {
        List<Row> rows = formRow == null ? List.of(tapRow, holdRow, colorRow) : List.of(tapRow, holdRow, colorRow, formRow);
        for (Row row : rows) {
            row.left().setY(panelY + row.y() + VALUE - 3);
            row.right().setY(panelY + row.y() + VALUE - 3);
            slideX(row.left(), ARROW_LEFT_X, panelX);
            slideX(row.right(), ARROW_RIGHT_X, panelX);
        }
        insideSwatch.setY(panelY + SWATCH_Y);
        edgeSwatch.setY(panelY + SWATCH_Y);
        slideX(insideSwatch, INSIDE_X, panelX);
        slideX(edgeSwatch, EDGE_X, panelX);
        picker.place(panelY + PICKER_Y);
        for (AbstractWidget widget : picker.widgets()) slideX(widget, (PANEL_W - BlastColorPicker.WIDTH) / 2, panelX);
        int buttonsX = (PANEL_W - BUTTON_W * 2 - BUTTON_GAP) / 2;
        cancel.setY(panelY + PANEL_H + BUTTON_GAP);
        save.setY(panelY + PANEL_H + BUTTON_GAP);
        slideX(cancel, buttonsX, panelX);
        slideX(save, buttonsX + BUTTON_W + BUTTON_GAP, panelX);
    }

    private static int auraColor() {
        StatsData stats = KiBlastKeys.stats();
        if (stats == null) return 0xFFFFFF;
        float[] rgb = ColorUtils.hexToRgb(stats.getCharacter().getActiveAuraColor());
        return ColorUtils.rgbToInt(rgb[0], rgb[1], rgb[2]) & 0xFFFFFF;
    }

    private void changeTap(int direction) {
        tap = BlastAttack.next(BlastAttack.choices(BlastTap.values(), tap,
                a -> a == BlastTap.BLAST || a == BlastTap.LASER && KiBlastKeys.laserAllowed() || a == BlastTap.SPREAD && KiBlastKeys.spreadAllowed()
                        || filled(a)), tap, direction);
        show(tap);
    }

    private void changeHold(int direction) {
        hold = BlastAttack.next(BlastAttack.choices(BlastHold.values(), hold,
                a -> a == BlastHold.VOLLEY || a == BlastHold.CHARGED && KiBlastKeys.chargeAllowed() || filled(a)), hold, direction);
        show(hold);
    }

    private static boolean filled(BlastAttack attack) {
        return KiBlastKeys.technique(attack.slot()) != null;
    }

    private void changeOwn() {
        own = !own;
        showOwn();
        showColored();
    }

    private void changeScope(int direction) {
        scope = scopes.get(Math.floorMod(scopes.indexOf(scope) + direction, scopes.size()));
        if (scope == Scope.FORM) load(KiBlastForms.of(form).orElseGet(this::style));
        if (scope == Scope.MAIN) load(KiBlastForms.main());
        showOwn();
        edit(editingEdge);
        showColored();
    }

    private void showOwn() {
        picker.setVisible(own);
        insideSwatch.active = own;
        edgeSwatch.active = own;
    }

    private void edit(boolean edge) {
        editingEdge = edge;
        picker.show(edge ? this.edge : inside);
    }

    private void pickColor(int rgb) {
        if (editingEdge) edge = rgb;
        else inside = rgb;
        showColored();
    }

    private void showColored() {
        show(tap.slot() < 0 ? tap : BlastTap.BLAST);
    }

    private void show(BlastAttack attack) {
        shown = attack;
        preview();
    }

    private void preview() {
        TechniqueData technique = KiBlastKeys.technique(shown.slot());
        TechniquePreview.show(technique instanceof KiAttackData ki ? ki : blast(shown == BlastTap.LASER, shown == BlastHold.CHARGED ? CHARGED_SIZE : 1f));
    }

    private KiAttackData blast(boolean laser, float sizeTimes) {
        KiAttackData ki = new KiAttackData();
        ki.setKiType(laser ? KiAttackData.KiType.LASER : KiAttackData.KiType.SMALL_BALL);
        ki.setUtility(KiAttackData.Utility.DAMAGE);
        ki.setSize(BLAST_SIZE * sizeTimes);
        ki.setSpeed(BLAST_SPEED);
        ki.setColorInterior(own ? inside : auraInside);
        ki.setColorExterior(own ? edge : auraEdge);
        ki.setColorOutline(0xFFFFFF);
        return ki;
    }

    private void saveAndClose() {
        if (scope == Scope.FORM) {
            KiBlastForms.put(form, style());
            onClose();
            return;
        }
        if (scope == Scope.EVERY) KiBlastForms.clearAll();
        else if (form != null) KiBlastForms.remove(form);
        edits.set(ZeroConfig.CLIENT.kiBlastTap, tap);
        edits.set(ZeroConfig.CLIENT.kiBlastHold, hold);
        edits.set(ZeroConfig.CLIENT.kiBlastOwnColors, own);
        if (own) {
            edits.set(ZeroConfig.CLIENT.kiBlastInside, BlastColor.hex(inside));
            edits.set(ZeroConfig.CLIENT.kiBlastEdge, BlastColor.hex(edge));
        }
        edits.save();
        onClose();
    }

    static Component title() {
        return Component.translatableWithFallback("gui.dmzzero.blast.title", "Ki Blast");
    }

    private static MutableComponent text(String key, String english, Object... args) {
        return font(Component.translatableWithFallback("gui.dmzzero.blast." + key, english, args));
    }

    private static MutableComponent font(MutableComponent text) {
        return text.withStyle(Style.EMPTY.withFont(DMZ_FONT));
    }

    private MutableComponent label(BlastAttack attack) {
        TechniqueData technique = KiBlastKeys.technique(attack.slot());
        if (technique != null) return font(Component.literal(attack.slot() + 1 + ": " + Callouts.readable(technique.getName(), technique.getId())));
        MutableComponent name = Component.translatableWithFallback(attack.key(), attack.english());
        return attack.slot() < 0 ? font(name) : text("empty", "%s (empty)", name);
    }

    @Override
    public void tick() {
        super.tick();
        picker.tick();
        LocalPlayer player = minecraft == null ? null : minecraft.player;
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
        TextUtil.drawCenteredStringWithBorder(g, font, font(title().copy()), middle, 8, GOLD);
        TextUtil.drawCenteredStringWithBorder(g, font, bind(), middle, 19, MUTED);
        TextUtil.drawCenteredStringWithBorder(g, font, tr("gui.dragonminez.skills.creator.camera_hint"), middle, getUiHeight() - 14, MUTED);
        g.pose().pushPose();
        g.pose().translate(panelX, panelY, 0);
        renderPanel(g);
        g.pose().popPose();
        super.render(g, x, y, partialTick);
        renderFocus(g);
        endUiScale(g);
    }

    private MutableComponent bind() {
        return text("bind", "%s + %s", KeyBinds.SECOND_FUNCTION_KEY.getTranslatedKeyMessage(), minecraft.options.keyUse.getTranslatedKeyMessage());
    }

    private void renderPanel(GuiGraphics g) {
        blit(g, MENU, 0, 0, 0, 0, PANEL_W, PANEL_H);
        blit(g, MENU, 17, PLATE_Y, 142, 22, 107, 21);
        TextUtil.drawCenteredStringWithBorder(g, font, text("attack", "Attack"), CENTER, PLATE_Y + 6, GOLD);
        renderRow(g, TAP_Y, text("tap", "Tap"), label(tap), tap == BlastTap.LASER && !KiBlastKeys.laserAllowed()
                || tap == BlastTap.SPREAD && !KiBlastKeys.spreadAllowed());
        renderRow(g, HOLD_Y, text("hold", "Hold"), label(hold), hold == BlastHold.CHARGED && !KiBlastKeys.chargeAllowed());
        renderRow(g, COLOR_Y, text("color", "Color"), own ? text("own", "Custom") : text("aura", "Aura"), false);
        if (!scopes.isEmpty()) renderScope(g);
    }

    private void renderScope(GuiGraphics g) {
        Component value = switch (scope) {
            case FORM -> text("form_only", "%s only", KiBlastForms.currentFormName());
            case MAIN -> text("main", "Main style");
            case EVERY -> text("every_form", "Every form");
        };
        Component note = switch (scope) {
            case FORM -> text("form_only_note", "Kept for this form");
            case MAIN -> text("main_note", "For forms without their own");
            case EVERY -> text("every_form_note", "Replaces each form's own");
        };
        renderRow(g, FORM_Y, text("style", "Style for"), value, false);
        renderFitted(g, note, FORM_Y + NOTE, NOTE_TEXT, MUTED);
    }

    private void renderRow(GuiGraphics g, int y, Component label, Component value, boolean notHere) {
        TextUtil.drawCenteredStringWithBorder(g, font, label, CENTER, y, GOLD);
        renderFitted(g, value, y + VALUE, 1f, notHere ? MUTED : WHITE);
        if (notHere) renderFitted(g, text("not_here", "Off on this server"), y + NOTE, NOTE_TEXT, MUTED);
    }

    private void renderFitted(GuiGraphics g, Component text, int y, float largest, int color) {
        float scale = Math.max(SMALLEST_TEXT, Math.min(largest, VALUE_W / (float) font.width(text)));
        Component fitted = font.width(text) * scale <= VALUE_W ? text
                : font(Component.literal(font.substrByWidth(text, (int) (VALUE_W / scale) - font.width("...")).getString() + "..."));
        g.pose().pushPose();
        g.pose().translate(CENTER, y + (1 - scale) * font.lineHeight / 2f, 0);
        g.pose().scale(scale, scale, 1);
        TextUtil.drawCenteredStringWithBorder(g, font, fitted, 0, 0, color);
        g.pose().popPose();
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
        return x >= 0 && x < PANEL_W && uiY >= panelY && uiY < panelY + PANEL_H + BUTTON_GAP + BUTTON_H + formHeight();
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
