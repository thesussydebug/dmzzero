package com.dmzzero.potential;

import com.dmzzero.DMZZero;
import com.dmzzero.Titles;
import com.dmzzero.ZeroConfig;
import com.dmzzero.ZeroWishes;
import com.dragonminez.common.wish.Wish;
import com.dragonminez.common.wish.wishes.CommandWish;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

public final class PotentialWish {
    public static final String NAME = "Raise my Potential";
    static final String COMMAND = "execute as %player% at @s run dmzzero potential wish";

    private PotentialWish() {
    }

    public static ZeroWishes.Offer offer() {
        return on() ? new ZeroWishes.Offer(wish(), ZeroConfig.SERVER.potentialWishDragons.get()) : null;
    }

    static Wish wish() {
        CommandWish w = new CommandWish(NAME, "Your Potential rises by 1, up to " + upTo() + ". Once per summoning.", COMMAND);
        w.setRepeatable(false);
        return w;
    }

    public static Wish find(String dragon) {
        return ZeroWishes.find(dragon, NAME);
    }

    public static Component refusal(ServerPlayer player, Component dragon) {
        if (on()) {
            PotentialService.ensureRolled(player);
            int now = PotentialData.of(player);
            if (Potential.wished(now, upTo()) != now) return null;
            if (Potential.isValid(now)) return refused("message.dmzzero.potential.wish.peak",
                    "Your Potential is already %s, as high as a wish can raise it. %s waits: right-click it to choose another wish.",
                    PotentialService.number(now), dragon);
        }
        return refused("message.dmzzero.potential.wish.none",
                "%s can't raise your Potential here. Right-click it to choose another wish.", dragon);
    }

    public static int grant(ServerPlayer player) {
        PotentialService.ensureRolled(player);
        int before = PotentialData.of(player);
        int after = on() ? Potential.wished(before, upTo()) : before;
        if (after == before) {
            player.sendSystemMessage(Component.translatableWithFallback("message.dmzzero.potential.wish.wasted",
                    "The wish couldn't raise your Potential, so it did nothing.").withStyle(ChatFormatting.RED));
            return 0;
        }
        PotentialService.set(player, after);
        PotentialLog.add(player, PotentialLog.How.WISH, before, after, ZeroWishes.granterKey(player));
        DMZZero.LOG.info("{} wished their Potential from {} to {}", player.getGameProfile().getName(), before, after);
        player.sendSystemMessage(Component.translatableWithFallback("message.dmzzero.potential.wish.granted",
                "Your wish is granted. Your Potential rises from %s to %s.", PotentialService.number(before), PotentialService.number(after)));
        Titles.show(player,
                Component.translatableWithFallback("title.dmzzero.potential.wish", "Potential Raised").withStyle(ChatFormatting.GOLD),
                PotentialService.risen(before, after), 10, 60, 20);
        PotentialService.celebrate(player);
        return after;
    }

    private static Component refused(String key, String english, Object... args) {
        return Component.translatableWithFallback(key, english, args).withStyle(ChatFormatting.RED);
    }

    static boolean on() {
        return ZeroConfig.SERVER.potentialWish.get() && !PotentialChoice.usesUltras();
    }

    static int upTo() {
        return ZeroConfig.SERVER.potentialWishUpTo.get();
    }
}
