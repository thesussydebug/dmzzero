package com.dmzzero.pattern;

import com.dmzzero.DMZZero;
import com.dmzzero.ZeroConfig;
import com.dmzzero.kishare.TossMath;
import com.dmzzero.network.PatternMenuS2C;
import com.dmzzero.network.ZeroNetwork;
import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

// the clothing pattern wish's picks: kept in PlayerPersisted.dmzzero.patternPicks until used, taken from a menu
// (PatternScreen) or by command. both are client input, so pick checks everything again
@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID)
public final class PatternPicks {
    private static final int WAIT_TICKS = 2;
    private static final String ROOT = "dmzzero";
    private static final String KEY = "patternPicks";
    private static final TossMath.Cooldowns WAITS = new TossMath.Cooldowns();
    private static List<Item> patterns;

    /** What became of a pick: "ok", or why not, and the line the player reads. */
    public record Result(String reason, Component line) {
    }

    private PatternPicks() {
    }

    /** Every DMZ clothing pattern, by item id, on either side. The item registry doesn't change while the game runs. */
    public static List<Item> patterns() {
        List<Item> known = patterns;
        if (known != null) return known;
        List<Item> found = new ArrayList<>();
        for (var e : ForgeRegistries.ITEMS.getEntries()) {
            ResourceLocation id = e.getKey().location();
            if (PatternMath.isPattern(id.getNamespace(), id.getPath())) found.add(e.getValue());
        }
        found.sort(Comparator.comparing(i -> String.valueOf(ForgeRegistries.ITEMS.getKey(i))));
        patterns = List.copyOf(found);
        return patterns;
    }

    public static int picks(Player p) {
        return Math.max(0, p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getCompound(ROOT).getInt(KEY));
    }

    public static void setPicks(Player p, int picks) {
        CompoundTag data = p.getPersistentData();
        CompoundTag persisted = data.getCompound(Player.PERSISTED_NBT_TAG);
        CompoundTag root = persisted.getCompound(ROOT);
        if (picks <= 0) root.remove(KEY);
        else root.putInt(KEY, Math.min(picks, PatternMath.MAX_PICKS));
        persisted.put(ROOT, root);
        data.put(Player.PERSISTED_NBT_TAG, persisted);
    }

    /** The wish: adds the configured picks and opens the menu. The new number of picks. */
    public static int grant(ServerPlayer p) {
        int granted = ZeroConfig.SERVER.patternPicks.get();
        setPicks(p, PatternMath.addPicks(picks(p), granted));
        p.sendSystemMessage(Component.translatableWithFallback("message.dmzzero.pattern.granted",
                "Shenron grants you %s clothing patterns of your choice. /dmzzero pattern opens the list again.", granted).withStyle(ChatFormatting.GOLD));
        open(p);
        return picks(p);
    }

    /** Opens the menu. "ok", or why not. */
    public static String open(ServerPlayer p) {
        Result no = blocked(p);
        if (no != null) {
            p.sendSystemMessage(no.line());
            return no.reason();
        }
        ZeroNetwork.send(p, new PatternMenuS2C(picks(p), true, Component.empty()));
        return "ok";
    }

    /** A Take in the menu, answered to the menu. "wait" when the last one was a moment ago, which gets no answer. */
    public static String request(ServerPlayer p, ResourceLocation id) {
        long now = p.getServer().getTickCount();
        if (WAITS.remaining(p.getUUID(), now) > 0) return "wait";
        WAITS.start(p.getUUID(), now, WAIT_TICKS);
        Result result = pick(p, id);
        ZeroNetwork.send(p, new PatternMenuS2C(picks(p), false, result.line()));
        return result.reason();
    }

    /** Gives the pattern and uses a pick, if the player may have it. */
    public static Result pick(ServerPlayer p, ResourceLocation id) {
        Result no = blocked(p);
        Item item = id == null ? null : ForgeRegistries.ITEMS.getValue(id);
        if (no == null && (item == null || !patterns().contains(item))) no = refusal("not_pattern", "That isn't a clothing pattern.");
        if (no != null) {
            p.sendSystemMessage(no.line());
            return no;
        }
        ItemStack stack = new ItemStack(item);
        Component got = Component.translatableWithFallback("message.dmzzero.pattern.picked", "You got %s.", stack.getHoverName());
        ItemHandlerHelper.giveItemToPlayer(p, stack);
        setPicks(p, picks(p) - 1);
        Component left = Component.translatableWithFallback("gui.dmzzero.pattern.left", "Picks left: %s", picks(p));
        p.sendSystemMessage(Component.empty().append(got).append(" ").append(left).withStyle(ChatFormatting.GOLD));
        p.level().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.UI_CARTOGRAPHY_TABLE_TAKE_RESULT, SoundSource.PLAYERS, 1f, 1f);
        return new Result("ok", got);
    }

    // why this player can't pick anything now, or null
    private static Result blocked(ServerPlayer p) {
        if (!ZeroConfig.SERVER.patternWish.get()) return refusal("off", "The clothing pattern wish is off on this server.");
        if (p.isDeadOrDying() || p.isSpectator()) return refusal("cannot", "You can't take a pattern right now.");
        if (picks(p) <= 0) return refusal("no_picks", "You have no clothing pattern picks. Shenron can grant some.");
        return null;
    }

    private static Component button(Component text, String command, Component hover) {
        return text.copy().withStyle(Style.EMPTY.withColor(ChatFormatting.GREEN).withBold(true)
                .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, command))
                .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, hover)));
    }

    private static Result refusal(String why, String english) {
        return new Result(why, Component.translatableWithFallback("message.dmzzero.pattern." + why, english).withStyle(ChatFormatting.GRAY));
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        register(event.getDispatcher());
    }

    static void register(CommandDispatcher<CommandSourceStack> d) {
        d.register(Commands.literal("dmzzero").then(Commands.literal("pattern")
                .executes(c -> "ok".equals(open(c.getSource().getPlayerOrException())) ? 1 : 0)
                .then(Commands.literal("pick").then(Commands.argument("pattern", ResourceLocationArgument.id())
                        .suggests((c, b) -> SharedSuggestionProvider.suggestResource(patterns().stream().map(ForgeRegistries.ITEMS::getKey), b))
                        .executes(c -> "ok".equals(pick(c.getSource().getPlayerOrException(), ResourceLocationArgument.getId(c, "pattern")).reason()) ? 1 : 0)))
                .then(Commands.literal("wish").requires(s -> s.hasPermission(2))
                        .executes(c -> ZeroConfig.SERVER.patternWish.get() ? grant(c.getSource().getPlayerOrException()) : 0))));
    }

    // picks left over from a wish wait for the player; a reminder when they come back
    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || !ZeroConfig.SERVER.patternWish.get()) return;
        int left = picks(p);
        if (left <= 0) return;
        p.sendSystemMessage(Component.translatableWithFallback("message.dmzzero.pattern.reminder",
                "You still have %s clothing pattern picks from Shenron. Type /dmzzero pattern to use them.", left).withStyle(ChatFormatting.GOLD).append(" ")
                .append(button(Component.translatableWithFallback("message.dmzzero.pattern.open", "[Pick]"), "/dmzzero pattern",
                        Component.translatableWithFallback("message.dmzzero.pattern.open_hover", "Show the patterns"))));
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        patterns = null;
        WAITS.clear();
    }
}
