package com.dmzzero.mixin.client;

import com.dmzzero.client.KiBlastKeys;
import com.dragonminez.client.events.ClientStatsEvents;
import com.dragonminez.client.util.KeyBinds;
import com.dragonminez.common.network.C2S.KiBlastC2S;
import com.dragonminez.common.network.NetworkHandler;
import com.dragonminez.common.stats.StatsData;
import net.minecraft.client.KeyMapping;
import net.minecraftforge.client.settings.KeyModifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.Slice;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ClientStatsEvents.class, remap = false)
public abstract class KiBlastInputMixin {
    private static final String TICK = "lambda$onClientTick$4";
    private static final String KEYS = "handleTechniqueSlotInput";
    private static final String SHOT = "Lcom/dragonminez/common/network/C2S/KiBlastC2S;<init>(ZZII)V";
    private static final String SHOT_END = "Lcom/dragonminez/common/network/C2S/KiBlastC2S;<init>(ZII)V";
    private static final String SEND = "Lcom/dragonminez/common/network/NetworkHandler;sendToServer(Ljava/lang/Object;)V";

    @ModifyArg(method = TICK, require = 0, index = 2, at = @At(value = "INVOKE", target = SHOT))
    private static int dmzzero$inside(int aura) {
        return KiBlastKeys.inside(aura);
    }

    @ModifyArg(method = TICK, require = 0, index = 3, at = @At(value = "INVOKE", target = SHOT))
    private static int dmzzero$edge(int aura) {
        return KiBlastKeys.edge(aura);
    }

    @Redirect(method = TICK, require = 0, slice = @Slice(from = @At(value = "INVOKE", target = SHOT)),
            at = @At(value = "INVOKE", target = SEND, ordinal = 0))
    private static void dmzzero$shot(Object packet) {
        if (!(packet instanceof KiBlastC2S shot) || !KiBlastKeys.useTechnique(((KiBlastC2SAccess) shot).dmzzero$volley())) NetworkHandler.sendToServer(packet);
    }

    @Redirect(method = TICK, require = 0, slice = @Slice(from = @At(value = "INVOKE", target = SHOT_END)),
            at = @At(value = "INVOKE", target = SEND, ordinal = 0))
    private static void dmzzero$shotEnd(Object packet) {
        if (!KiBlastKeys.takesEndOfShot()) NetworkHandler.sendToServer(packet);
    }

    @Inject(method = KEYS, require = 0, at = @At("HEAD"))
    private static void dmzzero$beforeKeys(StatsData data, boolean stunned, CallbackInfo ci) {
        KiBlastKeys.beforeKeys();
    }

    @Redirect(method = KEYS, require = 0, at = @At(value = "INVOKE",
            target = "Lcom/dragonminez/client/util/KeyBinds;isChordDown(Lnet/minecraft/client/KeyMapping;)Z"))
    private static boolean dmzzero$slotDown(KeyMapping slot) {
        return KiBlastKeys.presses(slot) || KeyBinds.isChordDown(slot);
    }

    @Redirect(method = KEYS, require = 0, at = @At(value = "INVOKE",
            target = "Lcom/dragonminez/client/util/KeyBinds;isBarModifierActive(Lnet/minecraftforge/client/settings/KeyModifier;)Z"))
    private static boolean dmzzero$secondBar(KeyModifier modifier) {
        return !KiBlastKeys.pressing() && KeyBinds.isBarModifierActive(modifier);
    }

    @Inject(method = KEYS, require = 0, at = @At("RETURN"))
    private static void dmzzero$afterKeys(StatsData data, boolean stunned, CallbackInfo ci) {
        KiBlastKeys.afterKeys();
    }
}
