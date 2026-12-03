package com.dmzzero.moon;

import com.dmzzero.DMZZero;
import com.dmzzero.ZeroConfig;
import com.dmzzero.ZeroWishes;
import com.dragonminez.common.network.NetworkHandler;
import com.dragonminez.common.network.S2C.SyncWishesS2C;
import com.dragonminez.common.wish.DragonWishRegistry;
import com.dragonminez.common.wish.Wish;
import com.dragonminez.common.wish.wishes.CommandWish;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.server.ServerLifecycleHooks;

@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID)
public final class MoonWish {
    public static final String NAME = "Bring back the moon";
    static final String DESCRIPTION = "The moon returns to the sky.";
    static final String[] DRAGONS = {"shenron", "porunga"};
    static final String COMMAND = "execute as %player% at @s run dmzzero moon wish";

    private MoonWish() {
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onServerStarted(ServerStartedEvent event) {
        update();
    }

    public static void update() {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null || DragonWishRegistry.getServerWishes() == null || !ZeroConfig.SERVER_SPEC.isLoaded()) return;
        boolean wanted = ZeroConfig.SERVER.moonWish.get() && anyGone(server);
        int changed = wanted ? ZeroWishes.add(wish(), DRAGONS) : ZeroWishes.remove(NAME);
        if (changed == 0) return;
        SyncWishesS2C lists = new SyncWishesS2C(DragonWishRegistry.getServerWishes());
        for (ServerPlayer p : server.getPlayerList().getPlayers()) NetworkHandler.sendToPlayer(lists, p);
    }

    public static boolean listed() {
        for (String dragon : DRAGONS) if (ZeroWishes.find(dragon, NAME) == null) return false;
        return true;
    }

    public static int grant(CommandSourceStack src) {
        int restored = 0;
        boolean wisherThere = false;
        for (ServerLevel level : src.getServer().getAllLevels()) {
            if (!MoonState.gone(level)) continue;
            Moon.restore(level);
            restored++;
            wisherThere |= src.getLevel() == level;
        }
        if (restored == 0) src.sendFailure(Component.translatableWithFallback("dmzzero.moon.notgone", "The moon is already in the sky."));
        else if (!wisherThere && src.getPlayer() != null) src.getPlayer().sendSystemMessage(Moon.back());
        return restored;
    }

    static Wish wish() {
        CommandWish w = new CommandWish(NAME, DESCRIPTION, COMMAND);
        w.setRepeatable(false);
        return w;
    }

    private static boolean anyGone(MinecraftServer server) {
        for (ServerLevel level : server.getAllLevels()) if (MoonState.gone(level)) return true;
        return false;
    }
}
