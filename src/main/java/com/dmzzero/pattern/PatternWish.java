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

// "clothing patterns of your choice": a wish Shenron can grant, dmz's own command wish like Heal the land. the command
// opens the menu (PatternPicks)
@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID)
public final class PatternWish {
    public static final String NAME = "Clothing patterns of your choice";
    static final String DRAGON = "shenron";
    static final String COMMAND = "execute as %player% at @s run dmzzero pattern wish";

    private PatternWish() {
    }

    // a world loads its wish lists before its config, so the wish is added again once the config is in
    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        addTo();
    }

    /** Called after dmz loads its wish lists: adds the wish to Shenron's when it isn't there yet. */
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
