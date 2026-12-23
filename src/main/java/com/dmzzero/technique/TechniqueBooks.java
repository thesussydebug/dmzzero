package com.dmzzero.technique;

import com.dmzzero.DMZZero;
import com.dmzzero.ZeroConfig;
import com.dmzzero.command.ZeroCommand;
import com.dmzzero.kishare.TossMath;
import com.dmzzero.twin.CombinedAttacks;
import com.dragonminez.common.network.NetworkHandler;
import com.dragonminez.common.network.S2C.ProgressionSyncS2C;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.stats.character.Status;
import com.dragonminez.common.stats.techniques.KiAttackData;
import com.dragonminez.common.stats.techniques.PredefinedTechniques;
import com.dragonminez.common.stats.techniques.TechniqueData;
import com.dragonminez.common.stats.techniques.Techniques;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID)
public final class TechniqueBooks {
    private static final String K = "message.dmzzero.techbook.";
    private static final long WAIT_MILLIS = 1000;
    private static final TossMath.Cooldowns WAITS = new TossMath.Cooldowns();

    private TechniqueBooks() {
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(ZeroCommand.root().then(ZeroCommand.TECHNIQUES.node()
                .then(Commands.literal("write").then(Commands.argument("technique", StringArgumentType.greedyString())
                        .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(choices(ctx.getSource().getPlayerOrException()), builder))
                        .executes(ctx -> code(write(ctx.getSource().getPlayerOrException(), StringArgumentType.getString(ctx, "technique")), "written"))))
                .then(Commands.literal("learn").executes(ctx -> code(learn(ctx.getSource().getPlayerOrException()), "learned")))));
    }

    private static int code(String result, String done) {
        return done.equals(result) ? 1 : 0;
    }

    private static List<String> choices(ServerPlayer player) {
        StatsData data = TechniqueSets.character(player);
        return data == null ? List.of() : TechniqueBookMath.choices(writable(data.getTechniques()));
    }

    private static Map<String, String> writable(Techniques techniques) {
        Map<String, String> names = new TreeMap<>();
        for (TechniqueData technique : techniques.getUnlockedTechniques().values()) {
            if (technique instanceof KiAttackData && !PredefinedTechniques.isPredefinedTechniqueId(technique.getId())) {
                names.put(technique.getId(), technique.getName());
            }
        }
        return TechniqueBookMath.shown(names);
    }

    public static String write(ServerPlayer player, String wanted) {
        StatsData data = TechniqueSets.character(player);
        String refused = refusal(player, data);
        if (refused != null) return refused;
        String id = TechniqueBookMath.find(writable(data.getTechniques()), wanted);
        if (id == null) return refuse(player, "unknown", "You have no ki attack of your own called %s.", wanted);
        if (CombinedAttacks.of(player, id) != null) return refuse(player, "combined", "%s is a combined attack, and a book only holds one.", wanted);
        ItemStack quill = player.getMainHandItem();
        if (!quill.is(Items.WRITABLE_BOOK)) return refuse(player, "quill", "Hold a Book and Quill to write a technique down.");
        if (!TechniqueBook.isBlank(quill)) return refuse(player, "writing", "This book has writing in it. Use an empty Book and Quill.");
        WAITS.start(player.getUUID(), Util.getMillis(), WAIT_MILLIS);
        String code = ((KiAttackData) data.getTechniques().getUnlockedTechniques().get(id)).generateExportCode();
        KiAttackData technique = TechniqueBook.read(code);
        if (technique == null) return refuse(player, "failed", "This technique couldn't be written down.");
        ItemStack book = TechniqueBook.of(technique, code, player.getGameProfile().getName(), price(technique));
        hand(player, quill, book);
        say(player, "written", "You wrote %s down. Anyone who opens the book can learn it.", book.getHoverName());
        return "written";
    }

    private static void hand(ServerPlayer player, ItemStack quill, ItemStack book) {
        if (!player.getAbilities().instabuild) quill.shrink(1);
        if (quill.isEmpty()) player.setItemInHand(InteractionHand.MAIN_HAND, book);
        else player.getInventory().placeItemBackInInventory(book);
    }

    public static String learn(ServerPlayer player) {
        StatsData data = TechniqueSets.character(player);
        String refused = refusal(player, data);
        if (refused != null) return refused;
        String code = TechniqueBook.codeFrom(player);
        if (code == null) return refuse(player, "no_book", "Open or hold a book with a technique written in it.");
        WAITS.start(player.getUUID(), Util.getMillis(), WAIT_MILLIS);
        KiAttackData technique = TechniqueBook.read(code);
        if (technique == null) return refuse(player, "damaged", "The technique in this book can't be read.");
        String name = TechniqueBookMath.shown(technique.getName(), technique.getId());
        Techniques techniques = data.getTechniques();
        if (knows(techniques, technique)) return refuse(player, "known", "You already know %s.", name);
        if (techniques.getUnlockedTechniques().size() >= Techniques.MAX_UNLOCKED_TECHNIQUES) {
            return refuse(player, "full", "You can't learn any more techniques.");
        }
        int price = price(technique);
        if (data.getResources().getTrainingPointsExact() < price) {
            return refuse(player, "tp", "Learning %s costs %s TP. You have %s.", name, number(price), number(data.getResources().getTrainingPointsExact()));
        }
        data.getResources().removeTrainingPoints(price);
        techniques.unlockTechnique(technique);
        NetworkHandler.sendToTrackingEntityAndSelf(new ProgressionSyncS2C(player), player);
        say(player, "learned", "You learned %s for %s TP.", name, number(price));
        return "learned";
    }

    private static boolean knows(Techniques techniques, KiAttackData technique) {
        return techniques.getUnlockedTechniques().values().stream().anyMatch(known -> known instanceof KiAttackData
                && Objects.equals(known.getName(), technique.getName()) && Objects.equals(known.getAuthor(), technique.getAuthor()));
    }

    private static int price(KiAttackData technique) {
        return TechniqueBookMath.price(technique.getTpCost(), ZeroConfig.SERVER.techniqueBookPrice.get());
    }

    private static String number(double value) {
        return String.format("%,d", (long) value);
    }

    private static String refusal(ServerPlayer player, StatsData data) {
        if (!ZeroConfig.SERVER.techniqueBooks.get()) return refuse(player, "off", "Technique books are turned off on this server.");
        if (data == null) return refuse(player, "cannot", "You can't do that right now.");
        Status status = data.getStatus();
        if (status.isFused() || status.getFusionPartnerUUID() != null) return refuse(player, "fused", "You can't do that while fused.");
        if (WAITS.remaining(player.getUUID(), Util.getMillis()) > 0) return refuse(player, "wait", "Wait a moment first.");
        return null;
    }

    private static void say(ServerPlayer player, String key, String english, Object... args) {
        player.sendSystemMessage(Component.translatableWithFallback(K + key, english, args).withStyle(ChatFormatting.GRAY));
    }

    private static String refuse(ServerPlayer player, String code, String english, Object... args) {
        player.sendSystemMessage(Component.translatableWithFallback(K + code, english, args).withStyle(ChatFormatting.RED));
        return code;
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        WAITS.clear();
    }
}
