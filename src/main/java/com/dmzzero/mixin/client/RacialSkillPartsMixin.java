package com.dmzzero.mixin.client;

import com.dmzzero.client.DietClient;
import com.dmzzero.client.TenaciousBodyClient;
import com.dragonminez.client.gui.character.util.RacialSkillParts;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.List;

// dmz's skills menu, its race selection and sparking's skills page all list racials from here
@Mixin(value = RacialSkillParts.class, remap = false, priority = 900)
public abstract class RacialSkillPartsMixin {
    @Unique
    private static boolean dmzzero$askingOthers;

    @Shadow
    private static List<RacialSkillParts.Part> build(String racialSkill, boolean android, boolean allVariants) {
        throw new AssertionError();
    }

    @Inject(method = "build", at = @At("HEAD"), cancellable = true, require = 0)
    private static void dmzzero$ourRacials(String racialSkill, boolean android, boolean allVariants,
                                          CallbackInfoReturnable<List<RacialSkillParts.Part>> cir) {
        if (dmzzero$askingOthers) return;
        List<RacialSkillParts.Part> parts;
        dmzzero$askingOthers = true;
        try {
            parts = new ArrayList<>(build(racialSkill, android, allVariants));
        } finally {
            dmzzero$askingOthers = false;
        }
        TenaciousBodyClient.addPart(parts, racialSkill, android, allVariants);
        DietClient.addParts(parts, racialSkill);
        cir.setReturnValue(parts);
    }
}
