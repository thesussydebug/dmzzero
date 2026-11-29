package com.dmzzero.punch;

import com.dmzzero.DMZZero;
import com.dmzzero.callout.CalloutMath;
import com.dmzzero.punch.PunchChampionMath.Champion;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

// /dmzzero pmchampion: one line, for anyone and from the console
@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID)
public final class PunchChampionCommand {
    private static final String K = "command.dmzzero.pmchampion.";

    private PunchChampionCommand() {
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("dmzzero").then(Commands.literal("pmchampion").executes(ctx -> show(ctx.getSource()))));
    }

    private static int show(CommandSourceStack source) {
        boolean on = PunchChampion.enabled();
        Champion champion = on ? PunchChampion.champion(source.getServer()) : null;
        Component line = !on ? Component.translatableWithFallback(K + "off", "The Punch Machine champion is turned off on this server.")
                : champion == null ? Component.translatableWithFallback(K + "none", "Nobody has hit a Punch Machine yet.") : line(champion);
        source.sendSuccess(() -> line, false);
        return champion == null ? 0 : 1;
    }

    /** "1,300,000 damage - Dolify - Kamehameha (Wave)", with whatever of the technique is known. */
    public static Component line(Champion c) {
        String damage = PunchMath.format(c.damage());
        return switch (PunchChampionMath.shape(c)) {
            case FULL -> Component.translatableWithFallback(K + "full", "%s damage - %s - %s (%s)", damage, c.name(), technique(c), type(c));
            case TYPE_ONLY -> Component.translatableWithFallback(K + "type_only", "%s damage - %s - (%s)", damage, c.name(), type(c));
            case TECHNIQUE_ONLY -> Component.translatableWithFallback(K + "technique_only", "%s damage - %s - %s", damage, c.name(), technique(c));
            case PLAIN -> Component.translatableWithFallback(K + "plain", "%s damage - %s", damage, c.name());
        };
    }

    // DMZ names its own techniques by lang key, which each reader sees in their language. a console has no DMZ lang, so it gets the key's last words
    private static Component technique(Champion c) {
        String name = c.technique();
        return CalloutMath.isNameKey(name) ? Component.translatableWithFallback(name, CalloutMath.wordsOf(name)) : Component.literal(name);
    }

    private static Component type(Champion c) {
        if ("ki".equals(c.type())) return Component.translatableWithFallback(K + "ki", "Ki");
        return Component.translatableWithFallback("technique.type." + c.type(), CalloutMath.wordsOf("technique.type." + c.type()));
    }
}
