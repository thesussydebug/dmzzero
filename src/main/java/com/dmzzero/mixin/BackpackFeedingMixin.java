package com.dmzzero.mixin;

import com.dmzzero.senzu.BackpackFeeding;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "net.p3pp3rf1y.sophisticatedcore.upgrades.feeding.FeedingUpgradeWrapper", remap = false)
public abstract class BackpackFeedingMixin {
    @Inject(method = "isEdible", at = @At("HEAD"), cancellable = true, require = 0)
    private static void dmzzero$keepSenzu(ItemStack food, LivingEntity eater, CallbackInfoReturnable<Boolean> cir) {
        if (BackpackFeeding.keeps(food)) cir.setReturnValue(false);
    }
}
