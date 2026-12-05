package com.dmzzero.mixin.client;

import com.dmzzero.client.PartyPotentials;
import com.dmzzero.client.SparkingPartyRow;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.UUID;

@Pseudo
@Mixin(targets = "com.yami.dmzsparking.client.menu.frame.PartyPage", remap = false)
public abstract class SparkingPartyPotentialMixin {
    private static final String TEXT = "Lcom/yami/dmzsparking/client/menu/MenuPaint;text(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;FFIZ)V";

    @Inject(method = "stats", require = 0, at = @At("HEAD"))
    private void dmzzero$noMember(CallbackInfo ci) {
        PartyPotentials.showing(null);
    }

    @ModifyArg(method = "stats", require = 0, at = @At(value = "INVOKE",
            target = "Lcom/dragonminez/client/gui/character/PartyStatsCache;get(Ljava/util/UUID;)Lcom/dragonminez/common/network/PartyPackets$MemberStats;"))
    private UUID dmzzero$member(UUID member) {
        PartyPotentials.showing(member);
        return member;
    }

    @ModifyArg(method = "statBlock", require = 0, index = 4, at = @At(value = "INVOKE", target = TEXT, ordinal = 0))
    private float dmzzero$statLabel(GuiGraphics g, Font font, Component text, float x, float y, int colour, boolean border) {
        SparkingPartyRow.label(text, x, y);
        return y;
    }

    @ModifyArg(method = "statBlock", require = 0, index = 4, at = @At(value = "INVOKE", target = TEXT, ordinal = 1))
    private float dmzzero$statValue(GuiGraphics g, Font font, Component text, float x, float y, int colour, boolean border) {
        SparkingPartyRow.value(g, font, text, x, y);
        return y;
    }
}
