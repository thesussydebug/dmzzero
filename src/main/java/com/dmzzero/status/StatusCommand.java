package com.dmzzero.status;

import com.dmzzero.ChatButtons;
import com.dmzzero.DMZZero;
import com.dmzzero.ZeroConfig;
import com.dmzzero.command.ZeroCommand;
import com.dmzzero.network.ZeroNetwork;
import com.dmzzero.settings.SettingsText;
import com.dmzzero.settings.SettingsTree;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID)
public final class StatusCommand {
    private static final String DOT = "\u2022 ";
    private static volatile Integer testPermission;

    private StatusCommand() {
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(ZeroCommand.root()
                .then(ZeroCommand.STATUS.node()
                        .executes(ctx -> send(ctx, src -> summary(src.getServer(), src.isPlayer())))
                        .then(Commands.literal("settings").executes(ctx -> send(ctx, src -> settings())))
                        .then(Commands.literal("ticks").executes(ctx -> send(ctx, src -> ticks(src.getServer()))))));
    }

    public static int permission() {
        Integer test = testPermission;
        return test != null ? test : ZeroConfig.SERVER.statusPermission.get();
    }

    public static void setTestPermission(Integer level) {
        testPermission = level;
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        testPermission = null;
    }

    private static int send(CommandContext<CommandSourceStack> ctx, Function<CommandSourceStack, List<Component>> page) {
        CommandSourceStack src = ctx.getSource();
        for (Component line : page.apply(src)) src.sendSuccess(() -> line, false);
        return 1;
    }

    public static List<Component> summary(MinecraftServer server, boolean chat) {
        List<Component> out = new ArrayList<>();
        out.add(t("title", "DMZ Zero %s, network protocol %s", version(DMZZero.MOD_ID), ZeroNetwork.protocol()).withStyle(ChatFormatting.GOLD));
        if (GeckoCheck.outdated() != null) out.add(dot(t("gecko", GeckoCheck.NOTE)).withStyle(ChatFormatting.YELLOW));
        List<String> missed = HookPlugin.missed();
        if (!missed.isEmpty()) out.add(dot(t("missed", "Hooks that found no target and do nothing: %s. A server admin can run /dmzzero debug report and attach the file to a bug report",
                StatusText.names(missed))).withStyle(ChatFormatting.YELLOW));
        out.add(dot(t("players", "Players: %s online", server.getPlayerCount())));
        SettingsSummary s = settingsSummary();
        out.add(dot(t("settings", "Server settings: %s of %s switches off (%s by default), %s changed from default", s.off().size(), s.switches(), s.offByDefault(),
                s.changed().size())).append(page("settings", "[Settings]", chat)));
        out.add(dot(tickTime()).append(page("ticks", "[Ticks]", chat)));
        return out;
    }

    public static List<Component> settings() {
        SettingsSummary s = settingsSummary();
        List<Component> out = new ArrayList<>();
        out.add(t("off", "Switches off (%s of %s, %s by default): %s", s.off().size(), s.switches(), s.offByDefault(), names(s.off())));
        if (s.changed().isEmpty()) {
            out.add(t("changedNone", "Changed from default: none"));
            return out;
        }
        out.add(t("changed", "Changed from default (%s):", s.changed().size()));
        for (SettingsSummary.Changed c : s.changed()) {
            out.add(dot(t("changedItem", "%s = %s (default %s)", c.path(), c.value(), c.fallback())));
        }
        return out;
    }

    public static List<Component> ticks(MinecraftServer server) {
        List<Component> out = new ArrayList<>();
        out.add(tickTime());
        Map<String, Integer> held = TickCost.held();
        Set<String> listed = new HashSet<>();
        boolean counted = false;
        if (TickCost.timing()) {
            for (TickWindow.Part p : TickCost.report().parts()) {
                listed.add(p.name());
                int count = held.getOrDefault(p.name(), 0);
                counted |= count > 0;
                out.add(dot(count == 0 ? t("part", "%s (%s): %s ms", label(p.name()), p.name(), StatusText.ms(p.ms()))
                        : t("partHeld", "%s (%s): %s ms, entries in memory: %s", label(p.name()), p.name(), StatusText.ms(p.ms()), count)));
            }
        }
        for (Map.Entry<String, Integer> e : held.entrySet()) {
            if (e.getValue() <= 0 || listed.contains(e.getKey())) continue;
            out.add(dot(t("heldOnly", "%s (%s), entries in memory: %s", label(e.getKey()), e.getKey(), e.getValue())));
            counted = true;
        }
        if (counted) out.add(t("heldHint", "If a feature's entries keep rising while nobody uses it, that points to a memory leak. "
                + "A server admin can run /dmzzero debug report and attach the file to a bug report"));
        return out;
    }

    private static MutableComponent tickTime() {
        if (!TickCost.timing()) return t("timingOff", "Tick time: off. Turn on [server.status] timing in config/dmzzero/server.toml");
        TickWindow.Report r = TickCost.report();
        if (r.ticks() == 0) return t("noTicks", "Tick time: nothing measured yet. Try again in a moment");
        return t("ticks", "Tick time: DMZ Zero %s ms of the server's %s ms per tick (%s), last %s seconds", StatusText.ms(r.totalMs()),
                StatusText.ms(r.wholeMs()), StatusText.percent(r.totalMs(), r.wholeMs()), StatusText.seconds(r.ticks()));
    }

    private static Component page(String name, String label, boolean chat) {
        String command = "/dmzzero status " + name;
        if (!chat) return Component.literal(" (" + command + ")");
        return Component.literal(" ").append(ChatButtons.plain(t("page." + name, label), ChatFormatting.AQUA, command, Component.literal(command)));
    }

    private static SettingsSummary settingsSummary() {
        return SettingsSummary.of(SettingsTree.of(ZeroConfig.SERVER_SPEC));
    }

    private static MutableComponent dot(Component line) {
        return Component.literal(DOT).append(line);
    }

    private static Component names(List<String> names) {
        return names.isEmpty() ? t("none", "none") : Component.literal(StatusText.names(names));
    }

    private static Component label(String section) {
        return Component.translatableWithFallback("dmzzero.config." + section, SettingsText.label(section));
    }

    private static MutableComponent t(String key, String english, Object... args) {
        return Component.translatableWithFallback("command.dmzzero.status." + key, english, args);
    }

    private static Component version(String mod) {
        return ModList.get().getModContainerById(mod).<Component>map(c -> Component.literal(c.getModInfo().getVersion().toString()))
                .orElseGet(Component::empty);
    }
}
