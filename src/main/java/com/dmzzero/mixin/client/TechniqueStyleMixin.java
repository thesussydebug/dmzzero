package com.dmzzero.mixin.client;

import com.dmzzero.client.ArrowRow;
import com.dmzzero.client.CombineChoice;
import com.dmzzero.client.CombineRows;
import com.dmzzero.client.CombineScreen;
import com.dragonminez.client.gui.character.TechniqueDraft;
import com.dragonminez.client.gui.character.TechniqueStyleScreen;
import com.dragonminez.client.gui.character.util.ScaledScreen;
import com.dragonminez.client.render.effects.TechniquePreview;
import com.dragonminez.common.stats.techniques.KiAttackData;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(TechniqueStyleScreen.class)
public abstract class TechniqueStyleMixin extends ScaledScreen {
    @Shadow(remap = false)
    @Final
    private Screen parent;
    @Shadow(remap = false)
    @Final
    private TechniqueDraft draft;
    @Shadow(remap = false)
    private float panelX;
    @Shadow(remap = false)
    private int panelY;

    @Unique
    private CombineRows dmzzero$rows;

    protected TechniqueStyleMixin(Component title) {
        super(title);
    }

    @Shadow(remap = false)
    private void layoutWidgets() {
        throw new AssertionError();
    }

    @Shadow(remap = false)
    private void syncPicker() {
        throw new AssertionError();
    }

    @Inject(method = "init", at = @At("TAIL"), require = 0)
    private void dmzzero$addRows(CallbackInfo ci) {
        dmzzero$rows = CombineRows.offered() ? new CombineRows(draft, this::dmzzero$changed) : null;
        if (dmzzero$rows == null) return;
        dmzzero$rows.all().forEach(row -> row.arrows().forEach(this::addRenderableWidget));
        panelY = Math.max(4, (getUiHeight() - CombineRows.HEIGHT) / 2);
        layoutWidgets();
    }

    @Unique
    private void dmzzero$changed() {
        CombineChoice choice = CombineRows.of(draft);
        if (choice.combined()) dmzzero$mixColors(choice.first(), choice.second());
        draft.recompute();
        TechniquePreview.show(draft.buildTechnique());
    }

    @Unique
    private void dmzzero$mixColors(KiAttackData first, KiAttackData second) {
        draft.setColor(TechniqueDraft.ColorTarget.INTERIOR, first.getColorExterior());
        draft.setColor(TechniqueDraft.ColorTarget.EXTERIOR, second.getColorExterior());
        draft.setColor(TechniqueDraft.ColorTarget.OUTLINE, second.getColorOutline());
        syncPicker();
    }

    @Inject(method = "layoutWidgets", at = @At("TAIL"), remap = false, require = 0)
    private void dmzzero$placeRows(CallbackInfo ci) {
        if (dmzzero$rows == null) return;
        dmzzero$rows.show();
        dmzzero$rows.upper().forEach(row -> dmzzero$place(row, CombineRows.FIRST_Y));
        dmzzero$place(dmzzero$rows.lower(), CombineRows.SECOND_Y);
    }

    @Unique
    private void dmzzero$place(ArrowRow row, int y) {
        row.place(panelY + y);
        slideX(row.left(), ArrowRow.LEFT_X, panelX);
        slideX(row.right(), ArrowRow.RIGHT_X, panelX);
    }

    @Inject(method = "renderPanel", at = @At("TAIL"), remap = false, require = 0)
    private void dmzzero$renderRows(GuiGraphics graphics, float mouseX, int mouseY, CallbackInfo ci) {
        if (dmzzero$rows != null) dmzzero$rows.render(graphics, font, panelY);
    }

    @Inject(method = "changeType", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void dmzzero$combinedStop(int direction, CallbackInfo ci) {
        KiAttackData.KiType[] types = KiAttackData.KiType.values();
        KiAttackData.KiType first = types[0], last = types[types.length - 1];
        CombineChoice choice = CombineRows.of(draft);
        if (choice.combined()) {
            draft.setType(direction > 0 ? first : last);
            TechniquePreview.show(draft.buildTechnique());
        } else if (draft.getType() != (direction > 0 ? last : first) || !choice.open()) {
            return;
        } else {
            dmzzero$changed();
        }
        ci.cancel();
    }

    @Inject(method = "openStats", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void dmzzero$openCombined(CallbackInfo ci) {
        if (minecraft == null || !CombineRows.of(draft).combined()) return;
        minecraft.setScreen(new CombineScreen(parent, draft));
        ci.cancel();
    }
}
