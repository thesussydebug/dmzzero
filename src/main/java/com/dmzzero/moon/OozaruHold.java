package com.dmzzero.moon;

import com.dmzzero.ZeroConfig;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.stats.character.Character;
import com.dragonminez.common.util.TransformationsHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameRules;

public final class OozaruHold {
    private OozaruHold() {
    }

    public static boolean refuses(ServerPlayer p, StatsData data, boolean everything) {
        if (!ZeroConfig.SERVER.moonHoldsOozaru.get() || !Moon.oozaru(data.getCharacter().getActiveFormData())) return false;
        if (!everything && !shrinks(data)) return false;
        MutableComponent why = FakeMoons.holds(p) ? byFakeMoon() : byMoon(p);
        if (why == null) return false;
        p.displayClientMessage(why.withStyle(ChatFormatting.GRAY), true);
        return true;
    }

    private static boolean shrinks(StatsData data) {
        Character character = data.getCharacter();
        if (character.hasActiveStackForm()) return false;
        if (character.isHasPreviousFormRecord()) return !MoonMath.oozaru(character.getPreviousForm());
        return !Moon.oozaru(TransformationsHelper.getPreviousForm(data));
    }

    private static MutableComponent byFakeMoon() {
        return Component.translatableWithFallback("dmzzero.fakeMoon.holds", "You stay an Oozaru until the Fake Moon is destroyed.");
    }

    private static MutableComponent byMoon(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        if (!Sunrise.moonlit(p) || !MoonState.hasMoon(level)) return null;
        boolean day = ZeroConfig.SERVER.moonDayReverts.get() && level.getGameRules().getBoolean(GameRules.RULE_DAYLIGHT);
        boolean destroyed = ZeroConfig.SERVER.moonRevertsOozaru.get() && Moon.destroyable() && !MoonState.gone(level);
        if (day && destroyed) return Component.translatableWithFallback("dmzzero.moon.holds", "You stay an Oozaru until daybreak, or until the moon is destroyed.");
        if (day) return Component.translatableWithFallback("dmzzero.moon.holds.day", "You stay an Oozaru until daybreak.");
        return destroyed ? Component.translatableWithFallback("dmzzero.moon.holds.destroyed", "You stay an Oozaru until the moon is destroyed.") : null;
    }
}
