package com.dmzzero.client;

import com.dragonminez.client.gui.buttons.TexturedTextButton;
import com.dragonminez.client.gui.character.TechniqueDraft;
import com.dragonminez.client.gui.character.TechniqueDraft.ColorTarget;
import com.dragonminez.client.gui.character.TechniqueStyleScreen;
import com.dragonminez.client.render.effects.TechniquePreview;
import com.dragonminez.client.util.TextUtil;
import com.dragonminez.common.stats.techniques.KiAttackData;
import com.dragonminez.common.stats.techniques.TechniqueData;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

import java.util.Locale;

public final class CombineScreen extends AttackPanelScreen {
    private static final int MAX_NAME = 32;
    private static final int NAME_Y = 38;
    private static final int FIELD_Y = 49;
    private static final int FIELD_W = 111;
    private static final int FIRST_Y = 68;
    private static final int SECOND_Y = 91;
    private static final int NUMBERS_Y = 118;
    private static final int LINE = 12;
    private static final int TP_Y = 172;
    private static final int TEXT_W = 122;
    private static final int DENIED = 0xFFFF6B6B;
    private static final int AFFORDABLE = 0xFF7CFDD6;

    private final TechniqueDraft draft;
    private final CombineChoice choice;
    private EditBox name;
    private TexturedTextButton back;
    private TexturedTextButton create;

    public CombineScreen(Screen parent, TechniqueDraft draft) {
        super(Component.translatable("gui.dragonminez.skills.creator.title"), parent);
        this.draft = draft;
        choice = CombineRows.of(draft);
    }

    @Override
    protected int belowButtons() {
        return 0;
    }

    @Override
    protected void init() {
        super.init();
        TechniquePreview.show(draft.buildTechnique());
        name = addRenderableWidget(new EditBox(font, 0, 0, FIELD_W, 12, tr("gui.dragonminez.skills.creator.name")));
        name.setMaxLength(MAX_NAME);
        name.setValue(choice.name());
        name.moveCursorToStart();
        name.setResponder(choice::rename);
        back = addRenderableWidget(button(tr("gui.dragonminez.skills.creator.back"), b -> minecraft.setScreen(new TechniqueStyleScreen(parent, draft))));
        create = addRenderableWidget(button(tr("gui.dragonminez.skills.create_skill"), b -> create()));
        layout();
        startPreview();
    }

    @Override
    protected void layout() {
        name.setY(panelY + FIELD_Y);
        slideX(name, (PANEL_W - FIELD_W) / 2, panelX);
        placeButtons(back, create);
    }

    @Override
    public void tick() {
        super.tick();
        name.tick();
        if (!choice.combined()) {
            onClose();
            return;
        }
        create.active = draft.canAfford() && !taken();
    }

    private boolean taken() {
        return CombinePicks.known(TechniqueData.generateId(minecraft.player.getName().getString(), choice.name())) != null;
    }

    private void create() {
        CombinePicks.create(choice.name(), choice.first(), choice.second(), draft.getColor(ColorTarget.INTERIOR),
                draft.getColor(ColorTarget.EXTERIOR), draft.getColor(ColorTarget.OUTLINE));
        onClose();
    }

    @Override
    protected Component subtitle() {
        return tr("gui.dragonminez.skills.creator.step", 2, 2);
    }

    @Override
    protected Component plate() {
        return CombineRows.text("type", "Combined");
    }

    @Override
    protected void renderPanel(GuiGraphics g) {
        KiAttackData first = choice.first(), second = choice.second();
        if (first == null || second == null) return;
        TextUtil.drawCenteredStringWithBorder(g, font, tr("gui.dragonminez.skills.creator.name"), CENTER, NAME_Y, ArrowRow.GOLD);
        renderAttack(g, CombineRows.text("first", "First attack"), first, FIRST_Y);
        renderAttack(g, CombineRows.text("second", "Second attack"), second, SECOND_Y);
        renderLine(g, tr("gui.dragonminez.technique.damage").append(": ").append(txt(choice.damagePercent() + "%")), NUMBERS_Y, ArrowRow.WHITE);
        renderLine(g, tr("gui.dragonminez.skills.creator.ki_cost_label").append(" ").append(txt(CombineRows.number(draft.getKiCost()))), NUMBERS_Y + LINE, ArrowRow.WHITE);
        renderLine(g, tr("gui.dragonminez.technique.cooldown").append(": ").append(seconds(choice.cooldownTicks())), NUMBERS_Y + LINE * 2, ArrowRow.WHITE);
        renderLine(g, tr("gui.dragonminez.technique.cast_time").append(": ").append(seconds(draft.getCast())), NUMBERS_Y + LINE * 3, ArrowRow.WHITE);
        if (taken()) {
            renderLine(g, CombineRows.text("taken", "You already have this name"), TP_Y, DENIED);
            return;
        }
        renderLine(g, tr("gui.dragonminez.skills.creator.tp_cost_label").append(" ").append(txt(CombineRows.number(draft.getTpCost()))), TP_Y,
                draft.canAfford() ? ArrowRow.WHITE : DENIED);
        renderLine(g, tr("gui.dragonminez.skills.creator.available_tp").append(" ").append(txt(CombineRows.number(draft.availableTrainingPoints()))), TP_Y + LINE,
                draft.canAfford() ? AFFORDABLE : DENIED);
    }

    private void renderAttack(GuiGraphics g, Component label, KiAttackData attack, int y) {
        TextUtil.drawCenteredStringWithBorder(g, font, label, CENTER, y, ArrowRow.GOLD);
        ArrowRow.renderFitted(g, font, CombineRows.value(attack), CENTER, y + ArrowRow.VALUE, TEXT_W, 1f, ArrowRow.WHITE);
    }

    private void renderLine(GuiGraphics g, Component line, int y, int color) {
        ArrowRow.renderFitted(g, font, line, CENTER, y, TEXT_W, 1f, color);
    }

    private Component seconds(int ticks) {
        return txt(String.format(Locale.ROOT, "%.1fs", ticks / 20f));
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        boolean enter = keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER;
        if (enter && create.active && !back.isFocused()) {
            create();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }
}
