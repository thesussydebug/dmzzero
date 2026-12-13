package com.dmzzero.garden;

import com.dmzzero.DMZZero;
import com.dmzzero.ZeroConfig;
import com.dmzzero.command.ZeroCommand;
import com.dmzzero.scouter.Scouters;
import com.mojang.authlib.GameProfile;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.GameProfileArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Collection;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID)
public final class GardenCommand {
    private static final String K = "command.dmzzero.garden.";

    private GardenCommand() {
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(ZeroCommand.root()
                .then(ZeroCommand.GARDEN.node()
                        .executes(ctx -> showOwn(ctx.getSource().getPlayerOrException()))
                        .then(Commands.argument("player", GameProfileArgument.gameProfile())
                                .requires(ZeroCommand.GARDEN_OTHERS::allowed)
                                .executes(ctx -> showOthers(ctx.getSource(), GameProfileArgument.getGameProfiles(ctx, "player"))))));
    }

    private static int showOwn(ServerPlayer player) {
        return show(player.server, player.getGameProfile(), player::sendSystemMessage, true);
    }

    private static int showOthers(CommandSourceStack src, Collection<GameProfile> profiles) {
        int shown = 0;
        for (GameProfile profile : profiles) shown += show(src.getServer(), profile, line -> src.sendSuccess(() -> line, false), false);
        return shown;
    }

    private static int show(MinecraftServer server, GameProfile who, Consumer<Component> say, boolean self) {
        if (!ZeroConfig.SERVER.gardenList.get()) {
            say.accept(line("disabled", "The garden list is turned off on this server.").withStyle(ChatFormatting.RED));
            return 0;
        }
        List<Component> growing = growing(server, who.getId());
        String name = who.getName();
        if (growing.isEmpty()) {
            say.accept(self ? line("none", "Nothing of yours is growing.") : line("none_other", "Nothing of %s's is growing.", name));
            return 0;
        }
        say.accept((self ? line("header", "Growing for you:") : line("header_other", "Growing for %s:", name)).withStyle(ChatFormatting.GOLD));
        growing.forEach(say);
        return growing.size();
    }

    public static List<Component> growing(MinecraftServer server, UUID id) {
        return Growth.of(server, id).stream().map(GardenCommand::describe).toList();
    }

    static String at(long pos) {
        BlockPos p = BlockPos.of(pos);
        return p.getX() + " " + p.getY() + " " + p.getZ();
    }

    private static Component describe(Growth g) {
        String at = at(g.pos()), world = Scouters.worldName(g.level());
        long left = g.ticksLeft(), hours = SenzuMath.hours(left);
        return switch (g.kind()) {
            case BUSH -> left == 0
                    ? line("bush_ripe", "Senzu bush at %s in %s: ripe.", at, world)
                    : hours == 1 ? line("bush_one", "Senzu bush at %s in %s: ripe in about an in-game hour.", at, world)
                    : line("bush", "Senzu bush at %s in %s: ripe in about %s in-game hours.", at, world, hours);
            case SPROUT -> left == 0
                    ? line("sprout_ready", "Saibaman seed at %s in %s: ready, and waiting for someone to come near.", at, world)
                    : line("sprout", "Saibaman seed at %s in %s: climbs out in %s seconds.", at, world, (left + 19) / 20);
            case TREE -> left == 0
                    ? line("tree_due", "Tree of Might at %s in %s: finishes growing when someone is near.", at, world)
                    : hours == 1 ? line("tree_one", "Tree of Might at %s in %s: grown in about an in-game hour.", at, world)
                    : line("tree", "Tree of Might at %s in %s: grown in about %s in-game hours.", at, world, hours);
            case FRUIT -> left == 0
                    ? line("tree_fruit_due", "Tree of Might at %s in %s: grown, with a fruit due.", at, world)
                    : hours == 1 ? line("tree_fruit_one", "Tree of Might at %s in %s: grown, next fruit in about an in-game hour.", at, world)
                    : line("tree_fruit", "Tree of Might at %s in %s: grown, next fruit in about %s in-game hours.", at, world, hours);
        };
    }

    private static MutableComponent line(String key, String english, Object... args) {
        return Component.translatableWithFallback(K + key, english, args);
    }
}
