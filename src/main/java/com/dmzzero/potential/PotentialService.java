package com.dmzzero.potential;

import com.dmzzero.DMZZero;
import com.dmzzero.Titles;
import com.dmzzero.network.ZeroNetwork;
import com.dragonminez.common.stats.StatsCapability;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.stats.StatsProvider;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

import java.util.Locale;

public final class PotentialService {
    private static final ResourceLocation DMZ_FONT = new ResourceLocation("dragonminez", "smooth");

    private PotentialService() {
    }

    public static boolean hasCharacter(ServerPlayer player) {
        StatsData data = StatsProvider.get(StatsCapability.INSTANCE, player).orElse(null);
        return data != null && data.getStatus().isHasCreatedCharacter();
    }

    public static int effective(ServerPlayer player) {
        return PotentialChoice.usesUltras() ? 0 : PotentialData.of(player);
    }

    public static void ensureRolled(ServerPlayer player) {
        if (PotentialChoice.usesUltras() || PotentialData.of(player) != 0 || !hasCharacter(player)) return;
        double[] chances = StatsProvider.get(StatsCapability.INSTANCE, player)
                .map(d -> Potential.chancesFor(d.getCharacter().getRaceName(), d.getCharacter().getCharacterClass())).orElseGet(Potential::chances);
        int potential = Potential.roll(player.getRandom().nextDouble(), chances);
        PotentialData.store(player, potential);
        PotentialLog.add(player, PotentialLog.How.ROLL, 0, potential, "");
        ZeroNetwork.sendPotential(player, potential);
        DMZZero.LOG.info("{} rolled Potential {}", player.getGameProfile().getName(), potential);
        player.sendSystemMessage(Component.translatableWithFallback(
                "message.dmzzero.potential.rolled", "Your Potential is %s.", number(potential)));
    }

    public static void set(ServerPlayer player, int potential) {
        PotentialData.store(player, potential);
        ZeroNetwork.sendPotential(player, potential);
        DMZZero.LOG.info("Potential of {} set to {}", player.getGameProfile().getName(), potential);
    }

    static void raise(ServerPlayer player, int before, int after, PotentialLog.How how, String by, Component line) {
        set(player, after);
        PotentialLog.add(player, how, before, after, by);
        player.sendSystemMessage(line);
        Titles.show(player,
                Component.translatableWithFallback("title.dmzzero.potential.wish", "Potential Raised").withStyle(ChatFormatting.GOLD),
                risen(before, after), 10, 60, 20);
        celebrate(player);
    }

    public static void sync(ServerPlayer player) {
        ZeroNetwork.sendPotential(player, effective(player));
    }

    public static void celebrate(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        double x = player.getX(), y = player.getY(), z = player.getZ();
        for (int i = 0; i < 12; i++) {
            level.sendParticles(ParticleTypes.END_ROD, x, y + i * 0.4, z, 6, 0.25, 0.1, 0.25, 0.02);
        }
        level.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, x, y + 1, z, 60, 0.5, 0.8, 0.5, 0.4);
        level.sendParticles(ParticleTypes.FLASH, x, y + 1, z, 1, 0, 0, 0, 0);
        level.playSound(null, x, y, z, SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.0f, 1.2f);
        level.playSound(null, x, y, z, SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.8f, 0.8f);
    }

    public static Component tooltipLine(int potential) {
        return Component.translatableWithFallback("gui.dmzzero.character_stats.tp_multiplier.potential", "Potential %s: x%s",
                        potential, times(Potential.tpMultiplier(potential)))
                .withStyle(Style.EMPTY.withFont(DMZ_FONT).withColor(color(potential)));
    }

    public static Component risen(int before, int after) {
        return Component.translatableWithFallback("title.dmzzero.awakening.sub", "Potential %s → %s", number(before), number(after));
    }

    public static MutableComponent number(int potential) {
        return Component.literal(Integer.toString(potential)).withStyle(color(potential), ChatFormatting.BOLD);
    }

    public static ChatFormatting color(int potential) {
        return switch (potential) {
            case 2 -> ChatFormatting.GREEN;
            case 3 -> ChatFormatting.AQUA;
            case 4 -> ChatFormatting.LIGHT_PURPLE;
            case 5 -> ChatFormatting.GOLD;
            default -> ChatFormatting.GRAY;
        };
    }

    public static String times(double multiplier) {
        String text = String.format(Locale.US, "%.2f", multiplier);
        if (text.endsWith("0")) text = text.substring(0, text.length() - 1);
        if (text.endsWith(".0")) text = text.substring(0, text.length() - 2);
        return text;
    }
}
