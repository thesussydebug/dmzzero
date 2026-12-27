package com.dmzzero.client;

import com.dmzzero.ZeroConfig;
import com.dmzzero.blast.BlastAttack;
import com.dmzzero.blast.BlastColor;
import com.dmzzero.blast.BlastHold;
import com.dmzzero.blast.BlastStyle;
import com.dmzzero.blast.BlastTap;
import com.dmzzero.settings.ConfigFiles;
import com.dmzzero.settings.SettingsEdits;
import com.dragonminez.client.gui.buttons.TexturedTextButton;
import com.dragonminez.client.render.effects.TechniquePreview;
import com.dragonminez.client.util.ColorUtils;
import com.dragonminez.client.util.KeyBinds;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.stats.techniques.KiAttackData;
import com.dragonminez.common.stats.techniques.TechniqueData;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import java.util.List;
import java.util.function.IntConsumer;

public final class KiBlastScreen extends AttackPanelScreen {
    private static final int TAP_Y = 34;
    private static final int HOLD_Y = 63;
    private static final int COLOR_Y = 92;
    private static final int SWATCH_Y = 116;
    private static final int PICKER_Y = 137;
    private static final int INSIDE_X = 14;
    private static final int EDGE_X = 78;
    private static final int FORM_Y = PANEL_H + BUTTON_GAP + BUTTON_H + 8;
    private static final float EDGE_SHADE = 0.85f;
    private static final float BLAST_SIZE = 0.5f;
    private static final float BLAST_SPEED = 1.5f;
    private static final float CHARGED_SIZE = 3f;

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
    private ArrowRow tapRow;
    private ArrowRow holdRow;
    private ArrowRow colorRow;
    private ArrowRow formRow;
    private BlastSwatch insideSwatch;
    private BlastSwatch edgeSwatch;
    private BlastColorPicker picker;
    private TexturedTextButton cancel;
    private TexturedTextButton save;

    public KiBlastScreen(Screen parent) {
        super(title(), parent);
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

    @Override
    protected void init() {
        super.init();
        tapRow = row(text("tap", "Tap"), this::changeTap);
        holdRow = row(text("hold", "Hold"), this::changeHold);
        colorRow = row(text("color", "Color"), direction -> changeOwn());
        formRow = scopes.isEmpty() ? null : row(text("style", "Style for"), this::changeScope);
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
        startPreview();
    }

    private ArrowRow row(Component label, IntConsumer change) {
        ArrowRow row = new ArrowRow(label, change);
        row.arrows().forEach(this::addRenderableWidget);
        return row;
    }

    @Override
    protected int belowButtons() {
        return scopes.isEmpty() ? 0 : FORM_Y + ArrowRow.NOTE + ArrowRow.VALUE - PANEL_H;
    }

    @Override
    protected void layout() {
        place(tapRow, TAP_Y);
        place(holdRow, HOLD_Y);
        place(colorRow, COLOR_Y);
        if (formRow != null) place(formRow, FORM_Y);
        insideSwatch.setY(panelY + SWATCH_Y);
        edgeSwatch.setY(panelY + SWATCH_Y);
        slideX(insideSwatch, INSIDE_X, panelX);
        slideX(edgeSwatch, EDGE_X, panelX);
        picker.place(panelY + PICKER_Y);
        for (AbstractWidget widget : picker.widgets()) slideX(widget, (PANEL_W - BlastColorPicker.WIDTH) / 2, panelX);
        placeButtons(cancel, save);
    }

    private static int auraColor() {
        StatsData stats = KiBlastKeys.stats();
        if (stats == null) return 0xFFFFFF;
        float[] rgb = ColorUtils.hexToRgb(stats.getCharacter().getActiveAuraColor());
        return ColorUtils.rgbToInt(rgb[0], rgb[1], rgb[2]) & 0xFFFFFF;
    }

    private void changeTap(int direction) {
        tap = BlastAttack.next(BlastAttack.choices(BlastTap.values(), tap,
                a -> allowed(a) || filled(a)), tap, direction);
        show(tap);
    }

    private void changeHold(int direction) {
        hold = BlastAttack.next(BlastAttack.choices(BlastHold.values(), hold,
                a -> a == BlastHold.VOLLEY || allowed(a) || filled(a)), hold, direction);
        show(hold);
    }

    private static boolean allowed(BlastTap tap) {
        return switch (tap) {
            case BLAST -> true;
            case LASER -> KiBlastKeys.laserAllowed();
            case SPREAD -> KiBlastKeys.spreadAllowed();
            case CHAIN -> KiBlastKeys.chainAllowed();
            default -> false;
        };
    }

    private static boolean allowed(BlastHold hold) {
        return hold == BlastHold.CHARGED && KiBlastKeys.chargeAllowed() || hold == BlastHold.TARGETS && KiBlastKeys.targetsAllowed();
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
        return ArrowRow.dmzFont(Component.translatableWithFallback("gui.dmzzero.blast." + key, english, args));
    }

    private MutableComponent label(BlastAttack attack) {
        TechniqueData technique = KiBlastKeys.technique(attack.slot());
        if (technique != null) return ArrowRow.dmzFont(Component.literal(attack.slot() + 1 + ": " + Callouts.readable(technique.getName(), technique.getId())));
        MutableComponent name = Component.translatableWithFallback(attack.key(), attack.english());
        return attack.slot() < 0 ? ArrowRow.dmzFont(name) : text("empty", "%s (empty)", name);
    }

    @Override
    public void tick() {
        super.tick();
        picker.tick();
    }

    @Override
    protected Component subtitle() {
        return text("bind", "%s + %s", KeyBinds.SECOND_FUNCTION_KEY.getTranslatedKeyMessage(), minecraft.options.keyUse.getTranslatedKeyMessage());
    }

    @Override
    protected Component plate() {
        return text("attack", "Attack");
    }

    @Override
    protected void renderPanel(GuiGraphics g) {
        renderRow(g, tapRow, TAP_Y, label(tap), tap.slot() < 0 && !allowed(tap));
        renderRow(g, holdRow, HOLD_Y, label(hold), (hold == BlastHold.CHARGED || hold == BlastHold.TARGETS) && !allowed(hold));
        renderRow(g, colorRow, COLOR_Y, own ? text("own", "Custom") : text("aura", "Aura"), false);
        if (!scopes.isEmpty()) renderScope(g);
    }

    private void renderRow(GuiGraphics g, ArrowRow row, int y, Component value, boolean notHere) {
        row.render(g, font, y, value, notHere ? ArrowRow.MUTED : ArrowRow.WHITE, notHere ? text("not_here", "Off on this server") : null);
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
        formRow.render(g, font, FORM_Y, value, ArrowRow.WHITE, note);
    }
}
