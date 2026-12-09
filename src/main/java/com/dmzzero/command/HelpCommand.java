package com.dmzzero.command;

import com.dmzzero.DMZZero;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.ParseResults;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.tree.CommandNode;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraftforge.event.CommandEvent;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID)
public final class HelpCommand {
    private HelpCommand() {
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(ZeroCommand.root()
                .executes(ctx -> send(ctx.getSource(), list(ctx.getSource())))
                .then(ZeroCommand.HELP.node()
                        .executes(ctx -> send(ctx.getSource(), list(ctx.getSource())))
                        .then(Commands.argument("command", StringArgumentType.word())
                                .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(literals(ctx.getSource()), builder))
                                .executes(ctx -> send(ctx.getSource(), detail(ctx.getSource(), StringArgumentType.getString(ctx, "command")))))));
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onRegisterBareCommands(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> d = event.getDispatcher();
        CommandNode<CommandSourceStack> zero = d.getRoot().getChild("dmzzero");
        for (ZeroCommand c : ZeroCommand.values()) {
            boolean top = c == ZeroCommand.SCOUTER_CHAT;
            CommandNode<CommandSourceStack> node = top ? d.getRoot().getChild(c.literal()) : zero == null ? null : zero.getChild(c.literal());
            if (node == null || node.getCommand() != null) continue;
            LiteralArgumentBuilder<CommandSourceStack> bare = Commands.literal(c.literal())
                    .executes(ctx -> send(ctx.getSource(), detail(ctx.getSource(), c.literal())));
            d.register(top ? bare : ZeroCommand.root().then(bare));
        }
    }

    @SubscribeEvent
    public static void onCommand(CommandEvent event) {
        ParseResults<CommandSourceStack> parse = event.getParseResults();
        if (!parse.getReader().canRead() && parse.getExceptions().isEmpty() && parse.getContext().getCommand() != null) return;
        List<String> nodes = parse.getContext().getNodes().stream().map(n -> n.getNode().getName()).toList();
        String literal = CommandText.ours(nodes, parse.getReader().getRemaining());
        if (literal == null) return;
        event.setCanceled(true);
        CommandSourceStack src = parse.getContext().getSource();
        List<Component> detail = detail(src, literal);
        boolean usable = usable(src).stream().anyMatch(c -> c.literal().equals(literal));
        if (usable) src.sendFailure(why(parse, literal));
        send(src, detail);
    }

    private static Component why(ParseResults<CommandSourceStack> parse, String literal) {
        return parse.getExceptions().values().stream().findFirst()
                .<Component>map(e -> ComponentUtils.fromMessage(e.getRawMessage()))
                .orElseGet(() -> t("help.cantRun", "%s can't run like that. Ways to use it:", CommandText.label(literal, false, false)));
    }

    public static List<ZeroCommand> usable(CommandSourceStack src) {
        return Arrays.stream(ZeroCommand.values()).filter(c -> c.allowed(src)).toList();
    }

    public static List<Component> list(CommandSourceStack src) {
        List<Component> out = new ArrayList<>();
        if (!ZeroCommand.HELP.allowed(src)) {
            out.add(t("help.notAllowed", "You can't use /dmzzero help on this server."));
            return out;
        }
        out.add(t("help.title", "DMZ Zero commands you can use. Click one to fill it in, or type /dmzzero help <command>.")
                .withStyle(ChatFormatting.GOLD));
        List<ZeroCommand> usable = usable(src);
        for (ZeroCommand c : usable) if (!c.ops()) out.add(line(c, src.isPlayer()));
        if (usable.stream().anyMatch(ZeroCommand::ops)) {
            out.add(t("help.ops", "For ops:").withStyle(ChatFormatting.GOLD));
            for (ZeroCommand c : usable) if (c.ops()) out.add(line(c, src.isPlayer()));
        }
        return out;
    }

    public static List<Component> detail(CommandSourceStack src, String literal) {
        List<ZeroCommand> matches = usable(src).stream().filter(c -> c.literal().equals(literal)).toList();
        if (matches.isEmpty()) return List.of(t("help.unknown", "No DMZ Zero command called %s that you can use. /dmzzero help lists them.", literal));
        List<Component> out = new ArrayList<>();
        for (ZeroCommand c : matches) {
            out.add(summary(c).withStyle(ChatFormatting.GOLD));
            for (String usage : c.usages()) out.add(Component.literal("  ").append(usage(usage, src.isPlayer())));
        }
        return out;
    }

    private static Set<String> literals(CommandSourceStack src) {
        Set<String> out = new LinkedHashSet<>();
        for (ZeroCommand c : usable(src)) out.add(c.literal());
        return out;
    }

    private static Component line(ZeroCommand c, boolean player) {
        return usage(c.usages().get(0), player).append(Component.literal(": ").withStyle(ChatFormatting.GRAY))
                .append(summary(c).withStyle(ChatFormatting.GRAY));
    }

    private static MutableComponent usage(String usage, boolean player) {
        MutableComponent text = Component.literal(usage).withStyle(ChatFormatting.AQUA);
        if (!player) return text;
        String fill = CommandText.prefill(usage);
        return text.withStyle(Style.EMPTY.withColor(ChatFormatting.AQUA)
                .withClickEvent(new ClickEvent(ClickEvent.Action.SUGGEST_COMMAND, fill))
                .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, t("help.fill", "Puts %s in the chat box", fill.trim()))));
    }

    private static MutableComponent summary(ZeroCommand c) {
        return Component.translatableWithFallback("command.dmzzero.help." + c.helpKey(), c.summary());
    }

    private static int send(CommandSourceStack src, List<Component> lines) {
        for (Component line : lines) src.sendSuccess(() -> line, false);
        return lines.size();
    }

    private static MutableComponent t(String key, String english, Object... args) {
        return Component.translatableWithFallback("command.dmzzero." + key, english, args);
    }
}
