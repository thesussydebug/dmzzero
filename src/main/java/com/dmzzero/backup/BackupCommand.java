package com.dmzzero.backup;

import com.dmzzero.DMZZero;
import com.dmzzero.command.ZeroCommand;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.io.IOException;
import java.nio.file.Path;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID)
public final class BackupCommand {
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private BackupCommand() {
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(ZeroCommand.root().then(ZeroCommand.BACKUP.node()
                .then(Commands.literal("list").then(Commands.argument("player", EntityArgument.player())
                        .executes(ctx -> list(ctx.getSource(), EntityArgument.getPlayer(ctx, "player")))))
                .then(Commands.literal("now").then(Commands.argument("player", EntityArgument.player())
                        .executes(ctx -> now(ctx.getSource(), EntityArgument.getPlayer(ctx, "player")))))
                .then(Commands.literal("restore").then(Commands.argument("player", EntityArgument.player())
                        .then(Commands.argument("number", IntegerArgumentType.integer(1))
                                .executes(ctx -> restore(ctx.getSource(), EntityArgument.getPlayer(ctx, "player"), IntegerArgumentType.getInteger(ctx, "number"))))))));
    }

    private static int now(CommandSourceStack src, ServerPlayer player) {
        boolean taken = Backups.take(player);
        if (taken) src.sendSuccess(() -> t("taken", "Backed up %s's character", name(player)), true);
        else src.sendFailure(t("notTaken", "%s has no character to back up right now", name(player)));
        return taken ? 1 : 0;
    }

    private static int list(CommandSourceStack src, ServerPlayer player) {
        Path folder = Backups.folder(player);
        Util.ioPool().execute(() -> {
            List<Component> lines = lines(player, folder);
            src.getServer().execute(() -> lines.forEach(line -> src.sendSuccess(() -> line, false)));
        });
        return 1;
    }

    private static List<Component> lines(ServerPlayer player, Path folder) {
        List<Component> out = new ArrayList<>();
        try {
            List<Long> times = BackupFiles.times(folder);
            if (times.isEmpty()) return List.of(t("none", "%s has no backups yet", name(player)));
            out.add(t("title", "Backups of %s, newest first:", name(player)).withStyle(ChatFormatting.GOLD));
            for (int i = 0; i < times.size(); i++) {
                CompoundTag backup = BackupFiles.read(folder, times.get(i));
                String command = "/dmzzero backup restore " + name(player) + " " + (i + 1);
                out.add(t("line", "  %s: %s, level %s", i + 1, TIME.format(Instant.ofEpochMilli(times.get(i)).atZone(ZoneId.systemDefault())), backup.getInt(Backups.LEVEL))
                        .withStyle(style -> style.withClickEvent(new ClickEvent(ClickEvent.Action.SUGGEST_COMMAND, command))));
            }
        } catch (IOException e) {
            DMZZero.LOG.error("Character backups in {} couldn't be read", folder, e);
            out.add(t("unreadable", "That backup couldn't be read"));
        }
        return out;
    }

    private static int restore(CommandSourceStack src, ServerPlayer player, int number) {
        Path folder = Backups.folder(player);
        Util.ioPool().execute(() -> {
            CompoundTag backup = read(folder, number);
            src.getServer().execute(() -> answer(src, player, number, backup));
        });
        return 1;
    }

    private static CompoundTag read(Path folder, int number) {
        try {
            List<Long> times = BackupFiles.times(folder);
            return number > times.size() ? null : BackupFiles.read(folder, times.get(number - 1));
        } catch (IOException e) {
            DMZZero.LOG.error("Character backups in {} couldn't be read", folder, e);
            return new CompoundTag();
        }
    }

    private static void answer(CommandSourceStack src, ServerPlayer player, int number, CompoundTag backup) {
        if (player.hasDisconnected()) {
            src.sendFailure(t("gone", "%s has left", name(player)));
            return;
        }
        if (backup == null) {
            src.sendFailure(t("noSuch", "%s has no backup number %s", name(player), number));
            return;
        }
        String result = Backups.restore(player, backup);
        switch (result) {
            case "restored" -> src.sendSuccess(() -> t("restored", "Restored backup %s of %s. How they were before it is now backup 1", number, name(player)), true);
            case "restoredNoCopy" -> src.sendSuccess(() -> t("restoredNoCopy", "Restored backup %s of %s. They had no character, so nothing was copied first",
                    number, name(player)), true);
            case "fused" -> src.sendFailure(t("fused", "%s is fused right now", name(player)));
            case "fighting" -> src.sendFailure(t("fighting", "%s is in a fight right now", name(player)));
            case "dead" -> src.sendFailure(t("dead", "%s is dead right now", name(player)));
            case "loading" -> src.sendFailure(t("loading", "%s's character is still loading", name(player)));
            default -> src.sendFailure(t("unreadable", "That backup couldn't be read"));
        }
    }

    private static String name(ServerPlayer player) {
        return player.getGameProfile().getName();
    }

    private static MutableComponent t(String key, String english, Object... args) {
        return Component.translatableWithFallback("command.dmzzero.backup." + key, english, args);
    }
}
