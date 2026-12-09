package com.dmzzero.cooldown;

import com.dmzzero.DMZZero;
import com.dmzzero.callout.TechniqueNames;
import com.dmzzero.command.ZeroCommand;
import com.dragonminez.common.stats.StatsCapability;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.stats.StatsProvider;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;

@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID)
public final class CooldownCommand {
    private CooldownCommand() {
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(ZeroCommand.root()
                .then(Commands.literal("cooldowns").requires(src -> src.isPlayer() && ZeroCommand.COOLDOWNS.allowed(src)).executes(ctx -> show(ctx.getSource()))));
    }

    private static int show(CommandSourceStack src) throws CommandSyntaxException {
        for (Component line : lines(src.getPlayerOrException())) src.sendSuccess(() -> line, false);
        return 1;
    }

    public static List<Component> lines(ServerPlayer player) {
        StatsData data = StatsProvider.get(StatsCapability.INSTANCE, player).orElse(null);
        List<CooldownList.Entry> entries = data == null ? List.of() : CooldownList.of(data.getCooldowns().getAllCooldowns());
        if (entries.isEmpty()) return List.of(Component.translatableWithFallback("command.dmzzero.cooldowns.none", "You have no cooldowns"));
        List<Component> out = new ArrayList<>();
        out.add(Component.translatableWithFallback("command.dmzzero.cooldowns.title", "Your cooldowns:").withStyle(ChatFormatting.GOLD));
        for (CooldownList.Entry e : entries) {
            out.add(Component.translatableWithFallback("command.dmzzero.cooldowns.line", "  %s: %s", name(player, e), CooldownList.text(e.seconds())));
        }
        return out;
    }

    private static Component name(ServerPlayer player, CooldownList.Entry entry) {
        if (entry.technique()) return TechniqueNames.realName(player, entry.id());
        return Component.translatableWithFallback("dmzzero.cooldown." + entry.key(), CooldownList.words(entry.key()));
    }
}
