package com.dmzzero.pattern;

import com.dmzzero.DMZZero;
import com.dmzzero.ZeroConfig;
import com.dmzzero.ZeroWishes;
import com.dragonminez.common.wish.DragonWishRegistry;
import com.dragonminez.common.wish.Wish;
import com.dragonminez.common.wish.wishes.CommandWish;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID)
public final class PatternWish {
    public static final String NAME = "Clothing patterns of your choice";
    static final String DRAGON = "shenron";
    static final String COMMAND = "execute as %player% at @s run dmzzero pattern wish";

    private PatternWish() {
    }

    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        addTo();
    }

    public static void addTo() {
        if (DragonWishRegistry.getServerWishes() == null || !ZeroConfig.SERVER_SPEC.isLoaded() || !ZeroConfig.SERVER.patternWish.get()) return;
        if (ZeroWishes.add(wish(), DRAGON) > 0) DMZZero.LOG.info("Added the clothing pattern wish to Shenron");
    }

    static Wish wish() {
        int picks = ZeroConfig.SERVER.patternPicks.get();
        CommandWish w = new CommandWish(NAME, "Pick " + picks + " gi, armor or outfit patterns from every one there is.", COMMAND);
        w.setRepeatable(true);
        return w;
    }

    public static Wish find(String dragon) {
        return ZeroWishes.find(dragon, NAME);
    }
}
