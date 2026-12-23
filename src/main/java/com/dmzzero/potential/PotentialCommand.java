package com.dmzzero.potential;

import com.dmzzero.ZeroWishes;
import com.dmzzero.command.ZeroCommand;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public final class PotentialCommand {

    private PotentialCommand() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(ZeroCommand.root()
                .then(ZeroCommand.POTENTIAL.node()
                        .executes(ctx -> show(ctx.getSource(), ctx.getSource().getPlayerOrException(), true))
                        .then(Commands.literal("wish").requires(ZeroCommand.POTENTIAL_OTHERS::allowed)
                                .executes(ctx -> PotentialWish.grant(ctx.getSource().getPlayerOrException())))
                        .then(Commands.argument("player", EntityArgument.player())
                                .requires(ZeroCommand.POTENTIAL_OTHERS::allowed)
                                .executes(ctx -> show(ctx.getSource(), EntityArgument.getPlayer(ctx, "player"), false))
                                .then(Commands.literal("set")
                                        .then(Commands.argument("value", IntegerArgumentType.integer(Potential.MIN, Potential.MAX))
                                                .executes(ctx -> set(ctx.getSource(), EntityArgument.getPlayer(ctx, "player"),
                                                        IntegerArgumentType.getInteger(ctx, "value"))))))));
    }

    private static int show(CommandSourceStack source, ServerPlayer player, boolean self) throws CommandSyntaxException {
        if (refusedForUltra(source)) return 0;
        int potential = PotentialData.of(player);
        if (potential == 0) {
            source.sendFailure(Component.translatableWithFallback("command.dmzzero.potential.none",
                    "%s has no Potential yet. It is rolled when the character is made.", player.getDisplayName()));
            return 0;
        }
        String tp = PotentialService.times(Potential.tpMultiplier(potential));
        String mastery = PotentialService.times(Potential.masteryMultiplier(potential));
        Component line = self
                ? Component.translatableWithFallback("command.dmzzero.potential.self",
                        "Your Potential: %s (TP x%s, form mastery x%s)", PotentialService.number(potential), tp, mastery)
                : Component.translatableWithFallback("command.dmzzero.potential.other",
                        "%s's Potential: %s (TP x%s, form mastery x%s)", player.getDisplayName(), PotentialService.number(potential), tp, mastery);
        source.sendSuccess(() -> line, false);
        List<PotentialLog.Entry> log = PotentialLog.of(player);
        if (log.isEmpty()) source.sendSuccess(() -> Component.translatableWithFallback("command.dmzzero.potential.log.none",
                "No record of how it got here: DMZ Zero keeps one from 0.19.0 on.").withStyle(ChatFormatting.GRAY), false);
        for (PotentialLog.Entry e : log) source.sendSuccess(() -> entry(e), false);
        source.sendSuccess(() -> rise(player, potential), false);
        return potential;
    }

    static Component entry(PotentialLog.Entry e) {
        String day = DateTimeFormatter.ISO_LOCAL_DATE.format(Instant.ofEpochMilli(e.at()).atZone(ZoneId.systemDefault()));
        Component from = PotentialService.number(e.from()), to = PotentialService.number(e.to());
        MutableComponent line = switch (e.how()) {
            case ROLL -> Component.translatableWithFallback("command.dmzzero.potential.log.roll", "%s  Rolled %s", day, to);
            case AWAKENING -> Component.translatableWithFallback("command.dmzzero.potential.log.awakening", "%s  %s → %s, %s's awakening",
                    day, from, to, Awakening.who(e.by()));
            case WISH -> e.by().isEmpty()
                    ? Component.translatableWithFallback("command.dmzzero.potential.log.wishAny", "%s  %s → %s, a wish", day, from, to)
                    : Component.translatableWithFallback("command.dmzzero.potential.log.wish", "%s  %s → %s, a wish to %s", day, from, to,
                    Component.translatable(e.by()));
            case ZENKAI -> Component.translatableWithFallback("command.dmzzero.potential.log.zenkai", "%s  %s → %s, a Zenkai", day, from, to);
            case OP -> Component.translatableWithFallback("command.dmzzero.potential.log.op", "%s  %s → %s, set by %s", day, from, to, e.by());
        };
        return line.withStyle(ChatFormatting.GRAY);
    }

    static Component rise(ServerPlayer player, int potential) {
        List<Component> ways = new ArrayList<>();
        if (potential < Potential.MAX && Awakening.canAwaken(Awakening.enabled(), Awakening.awakened(player), potential)) {
            ways.add(Component.translatableWithFallback("command.dmzzero.potential.rise.awakening", "a master's awakening (Guru, Elder Kai or Babidi)"));
        }
        if (ZenkaiPotential.canRaise(player, potential)) {
            ways.add(Component.translatableWithFallback("command.dmzzero.potential.rise.zenkai", "a Zenkai (%s chance each time)",
                    Potential.percentText(ZenkaiPotential.chance())));
        }
        if (PotentialWish.on() && ZeroWishes.offered(PotentialWish.NAME) && Potential.wished(potential, PotentialWish.upTo()) != potential) {
            ways.add(Component.translatableWithFallback("command.dmzzero.potential.rise.wish", "a wish to a dragon, up to %s", PotentialWish.upTo()));
        }
        if (ways.isEmpty()) return Component.translatableWithFallback("command.dmzzero.potential.rise.none", "Nothing more can raise it.")
                .withStyle(ChatFormatting.GRAY);
        Component last = ways.remove(ways.size() - 1);
        Component how = ways.isEmpty() ? last : Component.translatableWithFallback("command.dmzzero.potential.rise.or", "%s or %s",
                ComponentUtils.formatList(ways, Component.literal(", ")), last);
        return Component.translatableWithFallback("command.dmzzero.potential.rise", "Can still rise through %s.", how).withStyle(ChatFormatting.GRAY);
    }

    private static int set(CommandSourceStack source, ServerPlayer player, int potential) {
        if (refusedForUltra(source)) return 0;
        int before = PotentialData.of(player);
        PotentialService.set(player, potential);
        if (before != potential) PotentialLog.add(player, PotentialLog.How.OP, before, potential, source.getTextName());
        source.sendSuccess(() -> Component.translatableWithFallback("command.dmzzero.potential.set",
                "Set %s's Potential to %s.", player.getDisplayName(), PotentialService.number(potential)), true);
        return potential;
    }

    private static boolean refusedForUltra(CommandSourceStack source) {
        if (!PotentialChoice.usesUltras()) return false;
        source.sendFailure(Component.translatableWithFallback("command.dmzzero.potential.ultra",
                "This server uses DMZ Ultra's Potential instead of DMZ Zero's."));
        return true;
    }
}
