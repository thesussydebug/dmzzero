package com.dmzzero.moon;

import com.dmzzero.ZeroConfig;
import com.dmzzero.ZeroWishes;
import com.dragonminez.common.wish.DragonWishRegistry;
import com.dragonminez.common.wish.Wish;
import com.dragonminez.common.wish.wishes.CommandWish;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.server.ServerLifecycleHooks;

import java.util.List;
import java.util.Map;

public final class MoonWish {
    public static final String NAME = "Bring back the moon";
    static final String DESCRIPTION = "The moon returns to the sky.";
    static final String COMMAND = "execute as %player% at @s run dmzzero moon wish";

    private MoonWish() {
    }

    public static ZeroWishes.Offer offer() {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null || !ZeroConfig.SERVER.moonWish.get() || !anyGone(server)) return null;
        return new ZeroWishes.Offer(wish(), ZeroConfig.SERVER.moonWishDragons.get());
    }

    public static void update() {
        ZeroWishes.refresh();
    }

    public static boolean listed() {
        Map<String, List<Wish>> now = DragonWishRegistry.getServerWishes();
        if (now == null) return false;
        boolean any = false;
        for (String dragon : ZeroConfig.SERVER.moonWishDragons.get()) {
            if (!now.containsKey(dragon)) continue;
            if (ZeroWishes.find(dragon, NAME) == null) return false;
            any = true;
        }
        return any;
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
