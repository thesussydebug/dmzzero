package com.dmzzero.mixin.client;

import com.dmzzero.client.SkillsMenuEntries;
import com.dmzzero.client.PinnedTechniques;
import com.dragonminez.client.gui.character.SkillsMenuScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

@Mixin(value = SkillsMenuScreen.class, remap = false, priority = 900)
public abstract class SkillsMenuBlastMixin {
    @Shadow
    private String getDisplayNameForEntry(String entry) {
        throw new AssertionError();
    }

    @Redirect(method = "getVisibleSkillNames", require = 0,
            at = @At(value = "INVOKE", target = "Ljava/util/List;add(Ljava/lang/Object;)Z", ordinal = 0))
    private boolean dmzzero$addEntry(List<Object> entries, Object newSkill) {
        return SkillsMenuEntries.add(entries, newSkill);
    }

    @Inject(method = "getVisibleSkillNames", require = 0, at = @At("RETURN"))
    private void dmzzero$placeEntry(CallbackInfoReturnable<List<String>> cir) {
        SkillsMenuEntries.place(cir.getReturnValue());
        PinnedTechniques.order(cir.getReturnValue());
    }

    @Inject(method = "getDisplayNameForEntry", require = 0, at = @At("HEAD"), cancellable = true)
    private void dmzzero$nameEntry(String entry, CallbackInfoReturnable<String> cir) {
        String own = SkillsMenuEntries.name(entry);
        if (own != null) {
            cir.setReturnValue(own);
            return;
        }
        String pinned = PinnedTechniques.shownName(entry, e -> getDisplayNameForEntry(e));
        if (pinned != null) cir.setReturnValue(pinned);
    }

    @Redirect(method = "mouseClicked", remap = true, require = 0,
            at = @At(value = "INVOKE", target = "Ljava/util/List;get(I)Ljava/lang/Object;", remap = false, ordinal = 0))
    private Object dmzzero$pickEntry(List<?> entries, int index) {
        return PinnedTechniques.clicked(entries, SkillsMenuEntries.pick(entries.get(index)));
    }
}
