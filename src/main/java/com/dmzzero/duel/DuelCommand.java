package com.dmzzero.duel;

import com.dmzzero.command.ZeroCommand;
import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

public final class DuelCommand {

    private DuelCommand() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(ZeroCommand.root()
                .then(ZeroCommand.DUEL.node()
                        .then(Commands.literal("accept")
                                .executes(ctx -> ok(Duels.acceptLatest(ctx.getSource().getPlayerOrException())))
                                .then(Commands.argument("player", EntityArgument.player())
                                .executes(ctx -> ok(Duels.accept(ctx.getSource().getPlayerOrException(), EntityArgument.getPlayer(ctx, "player"))))))
                        .then(Commands.literal("decline")
                                .executes(ctx -> ok(Duels.declineLatest(ctx.getSource().getPlayerOrException())))
                                .then(Commands.argument("player", EntityArgument.player())
                                .executes(ctx -> ok(Duels.decline(ctx.getSource().getPlayerOrException(), EntityArgument.getPlayer(ctx, "player"))))))
                        .then(Commands.literal("off")
                                .executes(ctx -> ok(Duels.setOptOut(ctx.getSource().getPlayerOrException(), true))))
                        .then(Commands.literal("on")
                                .executes(ctx -> ok(Duels.setOptOut(ctx.getSource().getPlayerOrException(), false))))
                        .then(Commands.literal("record")
                                .executes(ctx -> record(ctx.getSource(), ctx.getSource().getPlayerOrException()))
                                .then(Commands.argument("player", EntityArgument.player())
                                        .executes(ctx -> record(ctx.getSource(), EntityArgument.getPlayer(ctx, "player")))))
                        .then(Commands.argument("player", EntityArgument.player())
                                .executes(ctx -> ok(Duels.challenge(ctx.getSource().getPlayerOrException(), EntityArgument.getPlayer(ctx, "player")))))));
    }

    private static int ok(String result) {
        return "ok".equals(result) || "declined".equals(result) ? 1 : 0;
    }

    private static int record(CommandSourceStack src, ServerPlayer player) {
        int[] s = Duels.score(player);
        int won = s[DuelMath.SCORE_WINS], lost = s[DuelMath.SCORE_LOSSES], drawn = s[DuelMath.SCORE_DRAWS];
        boolean self = src.getEntity() == player;
        src.sendSuccess(() -> self
                ? Component.translatableWithFallback("command.dmzzero.duel.record", "Duels: %s won, %s lost, %s drawn.", won, lost, drawn)
                : Component.translatableWithFallback("command.dmzzero.duel.record_other", "%s's duels: %s won, %s lost, %s drawn.",
                player.getGameProfile().getName(), won, lost, drawn), false);
        return 1;
    }
}
