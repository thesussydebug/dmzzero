package com.dmzzero.mixin.client;

import com.dmzzero.client.KiBlastMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

@Pseudo
@Mixin(targets = "com.yami.dmzsparking.client.menu.frame.SkillsPage", remap = false)
public abstract class SparkingSkillsBlastMixin {
    @Redirect(method = "visibleNames", require = 0,
            at = @At(value = "INVOKE", target = "Ljava/util/List;add(Ljava/lang/Object;)Z", ordinal = 0))
    private boolean dmzzero$addEntry(List<Object> entries, Object newSkill) {
        return KiBlastMenu.add(entries, newSkill);
    }

    @Inject(method = "visibleNames", require = 0, at = @At("RETURN"))
    private void dmzzero$placeEntry(CallbackInfoReturnable<List<String>> cir) {
        KiBlastMenu.place(cir.getReturnValue());
    }

    @Inject(method = "displayName", require = 0, at = @At("HEAD"), cancellable = true)
    private void dmzzero$nameEntry(String entry, CallbackInfoReturnable<String> cir) {
        if (KiBlastMenu.is(entry)) cir.setReturnValue(KiBlastMenu.name());
    }

    @Redirect(method = {"mouseClicked", "m_6375_"}, require = 0,
            at = @At(value = "INVOKE", target = "Ljava/util/List;get(I)Ljava/lang/Object;", ordinal = 0))
    private Object dmzzero$pickEntry(List<?> entries, int index) {
        return KiBlastMenu.pick(entries.get(index));
    }
}
