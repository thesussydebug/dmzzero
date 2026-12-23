package com.dmzzero.mixin.client;

import com.dmzzero.client.ArrowRow;
import com.dmzzero.client.CombinePicks;
import com.dmzzero.client.CombineRows;
import com.dragonminez.client.gui.character.TechniqueCreatorScreen;
import com.dragonminez.client.gui.character.TechniqueDraft;
import com.dragonminez.client.gui.character.util.ScaledScreen;
import com.dragonminez.common.stats.techniques.KiAttackData;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = TechniqueCreatorScreen.class, remap = false)
public abstract class TechniqueCreatorMixin extends ScaledScreen {
    @Unique
    private static final int dmzzero$MIDDLE = 172;
    @Unique
    private static final int dmzzero$UNDER_TITLE = 21;
    @Unique
    private static final int dmzzero$WIDTH = 220;

    @Shadow
    @Final
    private TechniqueDraft draft;
    @Shadow
    private int panelX;
    @Shadow
    private int panelY;

    protected TechniqueCreatorMixin(Component title) {
        super(title);
    }

    @Inject(method = "createSkill", require = 0, at = @At(value = "INVOKE", shift = At.Shift.AFTER,
            target = "Lnet/minecraftforge/network/simple/SimpleChannel;sendToServer(Ljava/lang/Object;)V"))
    private void dmzzero$addSecond(CallbackInfo ci) {
        KiAttackData second = CombineRows.of(draft).addedTo(draft.buildTechnique());
        if (second != null) CombinePicks.add(draft.resolveName(), second);
    }

    @ModifyArg(method = "renderHeader", require = 0, at = @At(value = "INVOKE", ordinal = 0,
            target = "Ljava/text/NumberFormat;format(D)Ljava/lang/String;"))
    private double dmzzero$shownKi(double own) {
        return CombineRows.of(draft).shownKi(draft.buildTechnique(), own);
    }

    @ModifyArg(method = "renderHeader", require = 0, at = @At(value = "INVOKE", ordinal = 1,
            target = "Lcom/dragonminez/client/gui/character/TechniqueCreatorScreen;txt(Ljava/lang/String;)Lnet/minecraft/network/chat/MutableComponent;"))
    private String dmzzero$shownSeconds(String own) {
        int seconds = CombineRows.of(draft).shownSeconds(draft.buildTechnique(), draft.getCooldown());
        return seconds == draft.getCooldown() ? own : String.valueOf(seconds);
    }

    @ModifyArg(method = "renderHeader", require = 0, at = @At(value = "INVOKE", ordinal = 1,
            target = "Ljava/text/NumberFormat;format(D)Ljava/lang/String;"))
    private double dmzzero$shownPrice(double own) {
        return CombineRows.of(draft).shownPrice(draft.buildTechnique(), own);
    }

    @ModifyArg(method = "renderBaseEffects", require = 0, at = @At(value = "INVOKE", ordinal = 0,
            target = "Lcom/dragonminez/client/gui/character/TechniqueCreatorScreen;txt(Ljava/lang/String;)Lnet/minecraft/network/chat/MutableComponent;"))
    private String dmzzero$shownDamage(String own) {
        return CombineRows.of(draft).shownDamage(draft.buildTechnique(), own);
    }

    @Inject(method = "renderHeader", at = @At("TAIL"), require = 0)
    private void dmzzero$nameSecond(GuiGraphics graphics, CallbackInfo ci) {
        Component added = CombineRows.addedLine(draft);
        if (added != null) ArrowRow.renderFitted(graphics, font, added, panelX + dmzzero$MIDDLE, panelY + dmzzero$UNDER_TITLE, dmzzero$WIDTH, 0.8f, ArrowRow.WHITE);
    }
}
