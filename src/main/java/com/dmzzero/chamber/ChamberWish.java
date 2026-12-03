package com.dmzzero.chamber;

import com.dmzzero.DMZZero;
import com.dmzzero.ZeroConfig;
import com.dmzzero.ZeroWishes;
import com.dragonminez.common.wish.DragonWishRegistry;
import com.dragonminez.common.wish.Wish;
import com.dragonminez.common.wish.wishes.CommandWish;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

// "more time in the Time Chamber": a wish Shenron and Porunga can grant. dmz's own command wish, like Heal the land
@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID)
public final class ChamberWish {
    public static final String NAME = "More time in the Time Chamber";
    static final String[] DRAGONS = {"shenron", "porunga"};
    static final String COMMAND = "execute as %player% at @s run dmzzero chamber wish";

    private ChamberWish() {
    }

    // a world loads its wish lists before its config, so the wish is added again once the config is in
    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        addTo();
    }

    /** Called after dmz loads its wish lists: adds the wish to each dragon that doesn't have it yet. */
    public static void addTo() {
        if (DragonWishRegistry.getServerWishes() == null || !ZeroConfig.SERVER_SPEC.isLoaded() || !ZeroConfig.SERVER.chamberWish.get()
                || ZeroConfig.SERVER.chamberLimitDays.get() <= 0) return;
        int added = ZeroWishes.add(wish(), DRAGONS);
        if (added > 0) DMZZero.LOG.info("Added the Time Chamber wish to {} dragon(s)", added);
    }

    static Wish wish() {
        int days = ZeroConfig.SERVER.chamberWishDays.get();
        CommandWish w = new CommandWish(NAME, "The Time Chamber's door opens for you for " + days + " more in-game days.", COMMAND);
        w.setRepeatable(true);
        return w;
    }

    public static Wish find(String dragon) {
        return ZeroWishes.find(dragon, NAME);
    }
}
