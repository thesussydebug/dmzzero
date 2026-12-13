package com.dmzzero;

import com.dmzzero.chamber.ChamberWish;
import com.dmzzero.heal.HealWish;
import com.dmzzero.moon.MoonWish;
import com.dmzzero.pattern.PatternWish;
import com.dmzzero.potential.PotentialWish;
import com.dragonminez.common.init.entities.dragon.DragonWishEntity;
import com.dragonminez.common.network.NetworkHandler;
import com.dragonminez.common.network.S2C.SyncWishesS2C;
import com.dragonminez.common.wish.DragonWishRegistry;
import com.dragonminez.common.wish.Wish;
import com.dragonminez.common.wish.WishManager;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.server.ServerLifecycleHooks;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;

@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID)
public final class ZeroWishes {
    public record Offer(Wish wish, List<? extends String> dragons) {
    }

    private static final Set<String> NAMES = Set.of(HealWish.NAME, ChamberWish.NAME, PatternWish.NAME, PotentialWish.NAME, MoonWish.NAME);
    private static final Set<String> PERSONAL = Set.of(ChamberWish.NAME, PatternWish.NAME, PotentialWish.NAME);
    private static final double DRAGON_REACH = 64;

    private ZeroWishes() {
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onServerStarted(ServerStartedEvent event) {
        refresh();
    }

    public static void addAll() {
        refresh();
    }

    public static boolean refresh() {
        Map<String, List<Wish>> now = DragonWishRegistry.getServerWishes();
        if (now == null || !ZeroConfig.SERVER_SPEC.isLoaded()) return false;
        List<Offer> offers = Stream.of(HealWish.offer(), ChamberWish.offer(), PatternWish.offer(), PotentialWish.offer(), MoonWish.offer())
                .filter(Objects::nonNull).toList();
        Map<String, List<Wish>> next = placed(now, offers);
        if (same(now, next)) return false;
        DragonWishRegistry.setServerWishes(Map.copyOf(next));
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server != null) {
            SyncWishesS2C lists = new SyncWishesS2C(DragonWishRegistry.getServerWishes());
            for (ServerPlayer p : server.getPlayerList().getPlayers()) NetworkHandler.sendToPlayer(lists, p);
        }
        return true;
    }

    public static Map<String, List<Wish>> placed(Map<String, List<Wish>> now, List<Offer> offers) {
        Map<String, List<Wish>> next = new HashMap<>();
        for (Map.Entry<String, List<Wish>> e : now.entrySet()) {
            Map<String, Wish> wanted = new LinkedHashMap<>();
            for (Offer o : offers) if (o.dragons().contains(e.getKey())) wanted.put(o.wish().getName(), o.wish());
            List<Wish> list = new ArrayList<>();
            for (Wish w : e.getValue()) {
                if (!NAMES.contains(w.getName())) list.add(w);
                else if (wanted.containsKey(w.getName())) list.add(wanted.remove(w.getName()));
            }
            list.addAll(wanted.values());
            next.put(e.getKey(), List.copyOf(list));
        }
        return next;
    }

    public static boolean offered(String name) {
        Map<String, List<Wish>> now = DragonWishRegistry.getServerWishes();
        if (now == null) return false;
        for (List<Wish> list : now.values()) if (has(list, name)) return true;
        return false;
    }

    static boolean same(Map<String, List<Wish>> a, Map<String, List<Wish>> b) {
        if (!a.keySet().equals(b.keySet())) return false;
        for (String dragon : a.keySet()) if (!signature(a.get(dragon)).equals(signature(b.get(dragon)))) return false;
        return true;
    }

    private static List<String> signature(List<Wish> wishes) {
        return wishes.stream().map(w -> w.getName() + "\n" + w.getDescription() + "\n" + w.isRepeatable()).toList();
    }

    public static boolean refused(ServerPlayer player, int dragonId, List<Integer> picked) {
        if (!(player.serverLevel().getEntity(dragonId) instanceof DragonWishEntity dragon) || dragon.isRemoved() || dragon.hasGrantedWish()
                || !player.getName().getString().equals(dragon.getOwnerName()) || dragon.getDragonDefinition() == null) return false;
        Component why = refusal(player, dragon.getDisplayName(), WishManager.getAllWishes().get(dragon.getDragonDefinition().getWishScreenId()), picked);
        if (why == null) return false;
        player.sendSystemMessage(why);
        return true;
    }

    public static Component refusal(ServerPlayer player, Component dragon, List<Wish> wishes, List<Integer> picked) {
        return refusal(player, dragon, wishes, picked, named(player));
    }

    public static Component refusal(ServerPlayer player, Component dragon, List<Wish> wishes, List<Integer> picked, boolean named) {
        if (wishes == null || picked == null) return null;
        for (Integer i : picked) {
            if (i == null || i < 0 || i >= wishes.size()) continue;
            String name = wishes.get(i).getName();
            if (PERSONAL.contains(name) && !named) return Component.translatableWithFallback("message.dmzzero.wish.twin",
                    "%s can't tell you apart from another player online with the same name. Right-click it to choose another wish.", dragon)
                    .withStyle(ChatFormatting.RED);
            Component why = PotentialWish.NAME.equals(name) ? PotentialWish.refusal(player, dragon)
                    : HealWish.NAME.equals(name) ? HealWish.refusal(player, dragon) : null;
            if (why != null) return why;
        }
        return null;
    }

    public static boolean named(ServerPlayer player) {
        String name = player.getGameProfile().getName();
        ServerPlayer found = player.server.getPlayerList().getPlayerByName(name);
        return named(name, player.getUUID(), found == null ? null : found.getUUID());
    }

    public static boolean named(String name, UUID wisher, UUID found) {
        return !name.matches("[A-Za-z0-9_]{1,16}") || found == null || found.equals(wisher);
    }

    public static Component granter(ServerPlayer player) {
        return dragonOf(player).map(d -> (Component) d.getDisplayName())
                .orElseGet(() -> Component.translatableWithFallback("message.dmzzero.wish.dragon", "The dragon"));
    }

    public static String granterKey(ServerPlayer player) {
        return dragonOf(player).map(d -> d.getType().getDescriptionId()).orElse("");
    }

    private static Optional<DragonWishEntity> dragonOf(ServerPlayer player) {
        String name = player.getName().getString();
        return player.serverLevel().getEntitiesOfClass(DragonWishEntity.class, player.getBoundingBox().inflate(DRAGON_REACH),
                        d -> name.equals(d.getOwnerName())).stream()
                .min(Comparator.comparing((DragonWishEntity d) -> !d.hasGrantedWish()).thenComparingDouble(d -> d.distanceToSqr(player)));
    }

    public static int add(Wish wish, String... dragons) {
        Map<String, List<Wish>> now = DragonWishRegistry.getServerWishes();
        if (now == null) return 0;
        Map<String, List<Wish>> next = new HashMap<>(now);
        int added = 0;
        for (String dragon : dragons) {
            List<Wish> list = next.get(dragon);
            if (list == null || has(list, wish.getName())) continue;
            List<Wish> more = new ArrayList<>(list);
            more.add(wish);
            next.put(dragon, List.copyOf(more));
            added++;
        }
        if (added > 0) DragonWishRegistry.setServerWishes(Map.copyOf(next));
        return added;
    }

    public static int remove(String name) {
        Map<String, List<Wish>> now = DragonWishRegistry.getServerWishes();
        if (now == null) return 0;
        Map<String, List<Wish>> next = new HashMap<>(now);
        int removed = 0;
        for (Map.Entry<String, List<Wish>> e : now.entrySet()) {
            if (!has(e.getValue(), name)) continue;
            next.put(e.getKey(), e.getValue().stream().filter(w -> !name.equals(w.getName())).toList());
            removed++;
        }
        if (removed > 0) DragonWishRegistry.setServerWishes(Map.copyOf(next));
        return removed;
    }

    public static boolean has(List<Wish> list, String name) {
        for (Wish w : list) if (name.equals(w.getName())) return true;
        return false;
    }

    public static Wish find(String dragon, String name) {
        Map<String, List<Wish>> now = DragonWishRegistry.getServerWishes();
        List<Wish> list = now == null ? null : now.get(dragon);
        if (list == null) return null;
        for (Wish w : list) if (name.equals(w.getName())) return w;
        return null;
    }
}
