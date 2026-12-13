package com.dmzzero.transfer;

import com.dmzzero.ChatButtons;
import com.dmzzero.DMZZero;
import com.dmzzero.ZeroConfig;
import com.dmzzero.backup.Backups;
import com.dmzzero.command.ZeroCommand;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID)
public final class TransferCommand {
    private static final DateTimeFormatter WHEN = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm", Locale.ROOT);

    private TransferCommand() {
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(ZeroCommand.root()
                .then(ZeroCommand.EXPORT.node().then(target()
                        .executes(ctx -> export(ctx.getSource(), EntityArgument.getPlayer(ctx, "player")))))
                .then(ZeroCommand.IMPORT.node().then(target().then(Commands.argument("file", StringArgumentType.word())
                        .suggests((ctx, builder) -> files(ctx.getSource().getServer(), builder))
                        .executes(ctx -> load(ctx.getSource(), EntityArgument.getPlayer(ctx, "player"), StringArgumentType.getString(ctx, "file"), false))
                        .then(Commands.literal("confirm")
                                .executes(ctx -> load(ctx.getSource(), EntityArgument.getPlayer(ctx, "player"), StringArgumentType.getString(ctx, "file"), true))))))
                .then(ZeroCommand.RESET.node().then(target().then(Commands.argument("part", StringArgumentType.word())
                        .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(Arrays.stream(ResetPart.values()).map(ResetPart::word), builder))
                        .executes(ctx -> reset(ctx.getSource(), EntityArgument.getPlayer(ctx, "player"), StringArgumentType.getString(ctx, "part"), false))
                        .then(Commands.literal("confirm")
                                .executes(ctx -> reset(ctx.getSource(), EntityArgument.getPlayer(ctx, "player"), StringArgumentType.getString(ctx, "part"), true)))))));
    }

    private static RequiredArgumentBuilder<CommandSourceStack, ?> target() {
        return Commands.argument("player", EntityArgument.player());
    }

    private static CompletableFuture<Suggestions> files(MinecraftServer server, SuggestionsBuilder builder) {
        Path folder = Transfer.folder(server);
        return CompletableFuture.supplyAsync(() -> {
            try {
                return SharedSuggestionProvider.suggest(TransferFiles.names(folder), builder).join();
            } catch (IOException e) {
                return builder.build();
            }
        }, Util.ioPool());
    }

    private static int export(CommandSourceStack src, ServerPlayer player) {
        if (off(src)) return 0;
        if (!Transfer.hasCharacter(player)) {
            src.sendFailure(t("export.none", "%s has no character to export", name(player)));
            return 0;
        }
        save(src, player, "", written -> src.sendSuccess(() -> t("export.done", "Exported %s to %s. Copy it into another server's world/dmzzero/exports to import it there.",
                name(player), copyable(written)), true));
        return 1;
    }

    private static int load(CommandSourceStack src, ServerPlayer player, String fileName, boolean confirm) {
        if (off(src)) return 0;
        Path file = TransferFiles.resolve(Transfer.folder(src.getServer()), fileName);
        if (file == null) {
            src.sendFailure(t("import.noSuch", "No export called %s", fileName));
            return 0;
        }
        Util.ioPool().execute(() -> {
            boolean there = Files.isRegularFile(file);
            CompoundTag tag = there ? readOrNull(file) : null;
            src.getServer().execute(() -> {
                if (there) loadRead(src, player, fileName, tag, confirm);
                else src.sendFailure(t("import.noSuch", "No export called %s", fileName));
            });
        });
        return 1;
    }

    private static void loadRead(CommandSourceStack src, ServerPlayer player, String fileName, CompoundTag tag, boolean confirm) {
        if (player.hasDisconnected()) {
            src.sendFailure(t("gone", "%s has left", name(player)));
            return;
        }
        String problem = Transfer.problem(tag);
        if (problem != null) {
            src.sendFailure("newer".equals(problem) ? t("import.newer", "%s was saved by a newer DMZ Zero than this one", fileName)
                    : t("import.unreadable", "%s couldn't be read", fileName));
            return;
        }
        if (!confirm) {
            src.sendSuccess(() -> preview(src.isPlayer(), player, fileName, tag), false);
            return;
        }
        if (refused(src, player)) return;
        save(src, player, "before-import", copy -> {
            if (refused(src, player)) return;
            String result = Transfer.load(player, tag);
            if (!"loaded".equals(result)) {
                src.sendFailure(why(player, result));
                return;
            }
            DMZZero.LOG.info("{} imported {} onto {}", src.getTextName(), fileName, name(player));
            src.sendSuccess(() -> t("import.done", "Imported %s onto %s. How they were before is in %s.", fileName, name(player), copyable(copy)), true);
            tell(src, player, t("import.told", "An op loaded a saved character onto you."));
        });
    }

    private static Component preview(boolean chat, ServerPlayer player, String fileName, CompoundTag tag) {
        String when = WHEN.format(Instant.ofEpochMilli(tag.getLong(Transfer.TIME)).atZone(ZoneId.systemDefault()));
        String owner = tag.getString(Transfer.NAME);
        MutableComponent line = tag.contains(Transfer.CHARACTER)
                ? t("import.preview", "%s holds %s's character (level %s), saved %s by DMZ Zero %s.", fileName, owner, tag.getInt(Transfer.LEVEL), when, tag.getString(Transfer.ZERO_VERSION))
                : t("import.previewZero", "%s holds only %s's DMZ Zero data, saved %s by DMZ Zero %s.", fileName, owner, when, tag.getString(Transfer.ZERO_VERSION));
        if (!owner.equals(name(player))) line.append(" ").append(t("import.otherPlayer", "It goes onto %s.", name(player)));
        String dmz = tag.getString(Transfer.DMZ_VERSION);
        if (!dmz.equals(Transfer.dmzVersion())) line.append(" ").append(t("import.otherDmz", "It came from DragonMineZ %s and this server runs %s.", dmz, Transfer.dmzVersion()));
        line.append(" ").append(t("import.copyFirst", "How %s is now is saved first.", name(player))).append(" ");
        String command = "/dmzzero import " + name(player) + " " + fileName + " confirm";
        return line.append(confirmation(chat, command, ChatFormatting.GREEN));
    }

    private static Component confirmation(boolean chat, String command, ChatFormatting color) {
        if (!chat) return Component.literal("(" + command + ")");
        return ChatButtons.bold(t("confirm", "[Confirm]"), color, command, Component.literal(command));
    }

    private static int reset(CommandSourceStack src, ServerPlayer player, String word, boolean confirm) {
        if (off(src)) return 0;
        ResetPart part = ResetPart.of(word);
        if (part == null) {
            src.sendFailure(t("reset.noSuch", "%s isn't a part. Choose potential, rival, records, diary, chamber or all", word));
            return 0;
        }
        if (!confirm) {
            String command = "/dmzzero reset " + name(player) + " " + part.word() + " confirm";
            src.sendSuccess(() -> t("reset.preview", "This resets %s's %s. How they are now is saved first, so /dmzzero import can bring it back.", name(player), what(part))
                    .append(" ").append(confirmation(src.isPlayer(), command, ChatFormatting.RED)), false);
            return 1;
        }
        if (refused(src, player)) return 0;
        save(src, player, "before-reset", copy -> {
            if (refused(src, player)) return;
            String result = Transfer.reset(player, part);
            if (!"reset".equals(result)) {
                src.sendFailure(why(player, result));
                return;
            }
            DMZZero.LOG.info("{} reset the {} of {}", src.getTextName(), part.word(), name(player));
            src.sendSuccess(() -> t("reset.done", "Reset %s's %s. How they were before is in %s.", name(player), what(part), copyable(copy)), true);
            tell(src, player, t("reset.told", "An op reset your %s.", what(part)));
        });
        return 1;
    }

    private static void save(CommandSourceStack src, ServerPlayer player, String reason, Consumer<String> then) {
        CompoundTag snapshot = Transfer.snapshot(player);
        Path folder = Transfer.folder(src.getServer());
        String name = TransferFiles.name(name(player), LocalDateTime.now(), reason);
        Util.ioPool().execute(() -> {
            try {
                String written = TransferFiles.write(folder, name, snapshot);
                src.getServer().execute(() -> {
                    if (player.hasDisconnected()) src.sendFailure(t("gone", "%s has left", name(player)));
                    else then.accept(written);
                });
            } catch (IOException e) {
                DMZZero.LOG.error("The export of {} couldn't be saved", name(player), e);
                src.getServer().execute(() -> src.sendFailure(t("unsaved", "The file couldn't be saved, so nothing was changed. The server log says why.")));
            }
        });
    }

    private static boolean refused(CommandSourceStack src, ServerPlayer player) {
        String busy = Backups.busy(player);
        if (busy == null) return false;
        src.sendFailure(why(player, busy));
        return true;
    }

    private static Component why(ServerPlayer player, String code) {
        return switch (code) {
            case "fused" -> t("fused", "%s is fused right now", name(player));
            case "fighting" -> t("fighting", "%s is in a fight right now", name(player));
            case "dead" -> t("dead", "%s is dead right now", name(player));
            case "loading" -> t("loading", "%s's character is still loading", name(player));
            default -> t("failed", "That didn't work: %s", code);
        };
    }

    private static Component what(ResetPart part) {
        return switch (part) {
            case POTENTIAL -> t("reset.part.potential", "Potential, which rolls again");
            case RIVAL -> t("reset.part.rival", "rival");
            case RECORDS -> t("reset.part.records", "duel and Null Realm battle records");
            case DIARY -> t("reset.part.diary", "training diary and time in each form");
            case CHAMBER -> t("reset.part.chamber", "Time Chamber days");
            case ALL -> t("reset.part.all", "DMZ Zero data, all of it");
        };
    }

    private static boolean off(CommandSourceStack src) {
        if (ZeroConfig.SERVER.characterTransfers.get()) return false;
        src.sendFailure(t("off", "Exports, imports and resets are off on this server ([server.characters] enabled)"));
        return true;
    }

    private static void tell(CommandSourceStack src, ServerPlayer player, Component line) {
        if (src.getEntity() != player) player.sendSystemMessage(line.copy().withStyle(ChatFormatting.GOLD));
    }

    private static Component copyable(String fileName) {
        return Component.literal(fileName).withStyle(Style.EMPTY.withColor(ChatFormatting.AQUA)
                .withClickEvent(new ClickEvent(ClickEvent.Action.COPY_TO_CLIPBOARD, fileName))
                .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, t("copy", "Copy the file name"))));
    }

    private static CompoundTag readOrNull(Path file) {
        try {
            return TransferFiles.read(file);
        } catch (IOException e) {
            DMZZero.LOG.error("The export {} couldn't be read", file, e);
            return null;
        }
    }

    private static String name(ServerPlayer player) {
        return player.getGameProfile().getName();
    }

    private static MutableComponent t(String key, String english, Object... args) {
        return Component.translatableWithFallback("command.dmzzero.transfer." + key, english, args);
    }
}
