package com.dmzzero.client;

import com.dmzzero.DMZZero;
import com.dmzzero.ZeroConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;

@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID, value = Dist.CLIENT)
public final class KeyClashes {
    static final String CATEGORY = "key.categories.dmzzero";
    static final String MINIGAMES = "key.categories.minigames.dragonminez";

    private KeyClashes() {
    }

    @SubscribeEvent
    public static void onLoggingIn(ClientPlayerNetworkEvent.LoggingIn event) {
        if (!ZeroConfig.CLIENT.keyClashes.get()) return;
        for (Component line : lines(Minecraft.getInstance().options.keyMappings)) event.getPlayer().displayClientMessage(line, false);
    }

    public static List<Component> lines(KeyMapping[] all) {
        List<Component> out = new ArrayList<>();
        for (int i = 0; i < all.length; i++) {
            for (int j = i + 1; j < all.length; j++) {
                KeyMapping ours = ours(all[i]) ? all[i] : ours(all[j]) ? all[j] : null;
                if (ours == null || all[i].isUnbound() || !all[i].same(all[j]) || apart(all[i], all[j])) continue;
                KeyMapping other = ours == all[i] ? all[j] : all[i];
                if (MINIGAMES.equals(other.getCategory()) || ours.getKeyConflictContext() instanceof TrainingContext t && t.idle()) continue;
                out.add(Component.translatableWithFallback("message.dmzzero.keys.clash",
                                "%s and %s (%s) are both on %s, so one press does both. Change one in Options, Controls, Key Binds.",
                                Component.translatable(ours.getName()), Component.translatable(other.getName()),
                                Component.translatable(other.getCategory()), ours.getTranslatedKeyMessage())
                        .withStyle(ChatFormatting.YELLOW));
            }
        }
        return out;
    }

    private static boolean apart(KeyMapping a, KeyMapping b) {
        return a.getKeyConflictContext() instanceof TrainingContext x && b.getKeyConflictContext() instanceof TrainingContext y && !x.conflicts(y);
    }

    private static boolean ours(KeyMapping key) {
        return CATEGORY.equals(key.getCategory());
    }
}
