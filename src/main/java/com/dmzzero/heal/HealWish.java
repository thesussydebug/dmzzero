package com.dmzzero.heal;

import com.dmzzero.DMZZero;
import com.dmzzero.ZeroConfig;
import com.dmzzero.ZeroWishes;
import com.dragonminez.common.wish.DragonWishRegistry;
import com.dragonminez.common.wish.Wish;
import com.dragonminez.common.wish.wishes.CommandWish;

@net.minecraftforge.fml.common.Mod.EventBusSubscriber(modid = DMZZero.MOD_ID)
public final class HealWish {
    public static final String NAME = "Heal the land";
    public static final String DESCRIPTION = "Everything ki fights broke in the world you're in comes back, all at once.";
    static final String[] DRAGONS = {"shenron", "porunga"};
    static final String COMMAND = "execute as %player% at @s run dmzzero heal wish";

    private HealWish() {
    }

    @net.minecraftforge.eventbus.api.SubscribeEvent
    public static void onServerStarted(net.minecraftforge.event.server.ServerStartedEvent event) {
        addTo();
    }

    public static void addTo() {
        if (DragonWishRegistry.getServerWishes() == null || !ZeroConfig.SERVER_SPEC.isLoaded() || !ZeroConfig.SERVER.healing.get()
                || !ZeroConfig.SERVER.healWish.get()) return;
        int added = ZeroWishes.add(wish(), DRAGONS);
        if (added > 0) DMZZero.LOG.info("Added the healing wish to {} dragon(s)", added);
    }

    static Wish wish() {
        CommandWish w = new CommandWish(NAME, DESCRIPTION, COMMAND);
        w.setRepeatable(true);
        return w;
    }

    public static Wish find(String dragon) {
        return ZeroWishes.find(dragon, NAME);
    }
}
