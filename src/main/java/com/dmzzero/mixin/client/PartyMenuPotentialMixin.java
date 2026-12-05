package com.dmzzero.mixin.client;

import com.dmzzero.client.PartyPotentials;
import com.dragonminez.client.gui.character.PartyMenuScreen;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.UUID;

@Mixin(value = PartyMenuScreen.class, remap = false)
public abstract class PartyMenuPotentialMixin {
    @ModifyArg(method = "renderRightPanelDetails", require = 0, at = @At(value = "INVOKE",
            target = "Lcom/dragonminez/client/gui/character/PartyStatsCache;get(Ljava/util/UUID;)Lcom/dragonminez/common/network/PartyPackets$MemberStats;"))
    private UUID dmzzero$member(UUID member) {
        PartyPotentials.showing(member);
        return member;
    }

    @Inject(method = "renderStatBlock", require = 0, at = @At("TAIL"))
    private void dmzzero$potential(GuiGraphics g, int x, int y, String race, String characterClass, int level, int str, int skp, int res, int vit,
                                   int pwr, int ene, CallbackInfo ci) {
        PartyPotentials.draw(g, x, y);
    }
}
