package com.dmzzero.potential;

import com.dmzzero.DMZZero;
import com.dmzzero.ZeroConfig;
import com.dragonminez.common.config.ConfigManager;
import com.dragonminez.common.stats.StatsCapability;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.stats.StatsProvider;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;
import java.util.Set;

public final class ZenkaiPotential {
    private static final Set<String> ZENKAI_SKILLS = Set.of("saiyan", "saiyanrevamp", "bioandroidrevamp");
    private static volatile double lastMultiplier = 1.0;
    private static volatile int scaled;
    @Nullable
    private static Double testChance;

    private ZenkaiPotential() {
    }

    public static double scale(StatsData data, double base, String source) {
        if (data == null || !(data.getPlayer() instanceof ServerPlayer player)) return base;
        int potential = PotentialService.effective(player);
        double multiplier = Potential.zenkaiMultiplier(potential, ZeroConfig.read(ZeroConfig.SERVER.zenkaiPerLevel, 1.0));
        lastMultiplier = multiplier;
        scaled++;
        if (multiplier <= 1.0) return base;
        DMZZero.LOG.debug("{} zenkai of {} x{} (Potential {})", source, player.getGameProfile().getName(), multiplier, potential);
        player.sendSystemMessage(Component.translatableWithFallback("message.dmzzero.zenkai.potential",
                "Your Potential %s strengthens the Zenkai (x%s).", PotentialService.number(potential),
                PotentialService.times(multiplier)).withStyle(ChatFormatting.GOLD));
        return base * multiplier;
    }

    public static void mayRaise(ServerPlayer player) {
        if (PotentialChoice.usesUltras() || !Potential.zenkaiRaises(player.getRandom().nextDouble(), chance())) return;
        int before = PotentialData.of(player), after = Awakening.raised(before);
        if (after == before) return;
        DMZZero.LOG.info("A Zenkai raised {}'s Potential from {} to {}", player.getGameProfile().getName(), before, after);
        PotentialService.raise(player, before, after, PotentialLog.How.ZENKAI, "",
                Component.translatableWithFallback("message.dmzzero.zenkai.raised",
                        "Your Zenkai draws out more of your potential. Your Potential rises from %s to %s.",
                        PotentialService.number(before), PotentialService.number(after)));
    }

    static boolean canRaise(ServerPlayer player, int potential) {
        return chance() > 0 && Awakening.raised(potential) != potential && hasZenkai(player);
    }

    static double chance() {
        if (testChance != null) return testChance;
        return ZeroConfig.SERVER.zenkaiRaises.get() ? ZeroConfig.SERVER.zenkaiRaiseChance.get() : 0;
    }

    public static void setTestChance(@Nullable Double percent) {
        testChance = percent;
    }

    private static boolean hasZenkai(ServerPlayer player) {
        return StatsProvider.get(StatsCapability.INSTANCE, player)
                .map(d -> ConfigManager.getRaceCharacter(d.getCharacter().getRaceName()))
                .map(race -> ZENKAI_SKILLS.contains(String.valueOf(race.getRacialSkill()).toLowerCase(Locale.ROOT)))
                .orElse(false);
    }

    public static double lastMultiplier() {
        return lastMultiplier;
    }

    public static int scaledCount() {
        return scaled;
    }
}
