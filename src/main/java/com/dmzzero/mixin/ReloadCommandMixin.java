package com.dmzzero.mixin;

import com.dmzzero.settings.ServerSettings;
import com.dragonminez.server.commands.ReloadCommand;
import net.minecraft.commands.CommandSourceStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = ReloadCommand.class, remap = false)
public abstract class ReloadCommandMixin {
    @Inject(method = "executeReload(Lnet/minecraft/commands/CommandSourceStack;Ljava/lang/String;)I",
            at = @At(value = "INVOKE", target = "Lcom/dragonminez/common/config/ConfigManager;reload()V", shift = At.Shift.AFTER), require = 0)
    private static void dmzzero$settings(CommandSourceStack source, String target, CallbackInfoReturnable<Integer> cir) {
        ServerSettings.reload(source);
    }
}
