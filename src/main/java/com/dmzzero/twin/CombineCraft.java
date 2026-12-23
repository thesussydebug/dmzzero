package com.dmzzero.twin;

import com.dmzzero.DMZZero;
import com.dmzzero.ZeroConfig;
import com.dmzzero.callout.TechniqueNames;
import com.dmzzero.kishare.TossMath;
import com.dragonminez.common.network.NetworkHandler;
import com.dragonminez.common.network.S2C.ProgressionSyncS2C;
import com.dragonminez.common.stats.StatsCapability;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.stats.StatsProvider;
import com.dragonminez.common.stats.character.Status;
import com.dragonminez.common.stats.techniques.KiAttackData;
import com.dragonminez.common.stats.techniques.PredefinedTechniques;
import com.dragonminez.common.stats.techniques.TechniqueData;
import com.dragonminez.common.stats.techniques.Techniques;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Map;

@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID)
public final class CombineCraft {
    public static final int MAX_NAME = 64;
    private static final String K = "message.dmzzero.combine.";
    private static final long WAIT_MILLIS = 250;
    private static final int RGB = 0xFFFFFF;
    private static final TossMath.Cooldowns WAITS = new TossMath.Cooldowns();
    private static Rules testRules;

    public record Rules(boolean create, int limit) {
    }

    public record Order(String name, String first, String second, int inside, int edge, int outline) {
    }

    private CombineCraft() {
    }

    static Rules rules() {
        return testRules != null ? testRules : new Rules(ZeroConfig.SERVER.twinCreate.get(), ZeroConfig.SERVER.twinLimit.get());
    }

    public static void setTestRules(Rules rules) {
        testRules = rules;
    }

    public static String request(ServerPlayer player, Order order) {
        String result = make(player, order);
        String english = switch (result) {
            case "combined", "wait" -> null;
            case "off" -> "Combining attacks is turned off on this server.";
            case "fused" -> "You can't do that while fused.";
            case "unknown" -> "You don't know that attack.";
            case "kind" -> "Those attacks can't be combined.";
            case "limit" -> "A combined attack can't be combined again.";
            case "name" -> "You already have an attack with that name.";
            case "full" -> "You can't learn any more attacks.";
            case "tp" -> "You don't have enough TP to combine them.";
            default -> "You can't do that right now.";
        };
        if (english != null) player.displayClientMessage(Component.translatableWithFallback(K + result, english).withStyle(ChatFormatting.RED), true);
        return result;
    }

    private static String make(ServerPlayer player, Order order) {
        if (!ZeroConfig.SERVER.twinBeam.get() || !rules().create()) return "off";
        StatsData data = StatsProvider.get(StatsCapability.INSTANCE, player).orElse(null);
        if (data == null || !player.isAlive() || player.isSpectator() || !data.getStatus().isHasCreatedCharacter()) return "cannot";
        Status status = data.getStatus();
        if (status.isFused() || status.getFusionPartnerUUID() != null) return "fused";
        long now = Util.getMillis();
        if (WAITS.remaining(player.getUUID(), now) > 0) return "wait";
        WAITS.start(player.getUUID(), now, WAIT_MILLIS);
        TechniqueData second = data.getTechniques().getUnlockedTechniques().get(order.second());
        if (second == null) return "unknown";
        if (!TwinRules.joins(second)) return "kind";
        return order.first().isEmpty() ? add(player, data, order, (KiAttackData) second) : create(player, data, order, (KiAttackData) second);
    }

    private static String create(ServerPlayer player, StatsData data, Order order, KiAttackData second) {
        Map<String, TechniqueData> known = data.getTechniques().getUnlockedTechniques();
        if (!(known.get(order.first()) instanceof KiAttackData first)) return "unknown";
        if (first == second || !TwinRules.shapes(first)) return "kind";
        Combined inFirst = CombinedAttacks.of(player, first.getId()), inSecond = CombinedAttacks.of(player, second.getId());
        if (!fits(inFirst, inSecond)) return "limit";
        KiAttackData made = TwinRules.copy(first);
        made.setName(name(order.name()));
        made.setAuthor(player.getName().getString());
        made.setId(TechniqueData.generateId(made.getAuthor(), made.getName()));
        made.setExperience(0);
        made.setColorInterior(order.inside() & RGB);
        made.setColorExterior(order.edge() & RGB);
        made.setColorOutline(order.outline() & RGB);
        if (known.containsKey(made.getId()) || reserved(made.getId())) return "name";
        if (known.size() >= Techniques.MAX_UNLOCKED_TECHNIQUES) return "full";
        if (!pays(data, TwinRules.price(first) + TwinRules.price(second))) return "tp";
        data.getTechniques().unlockTechnique(made);
        return done(player, data, made, first, second, Combined.learned(first, inFirst, second, inSecond));
    }

    private static String add(ServerPlayer player, StatsData data, Order order, KiAttackData second) {
        String id = TechniqueData.generateId(player.getName().getString(), name(order.name()));
        if (!(data.getTechniques().getUnlockedTechniques().get(id) instanceof KiAttackData made)) return "unknown";
        if (made == second || reserved(id) || !TwinRules.carries(made)) return "kind";
        Combined inSecond = CombinedAttacks.of(player, second.getId());
        if (!fits(null, inSecond)) return "limit";
        if (!pays(data, TwinRules.price(second))) return "tp";
        return done(player, data, made, made, second, Combined.added(second, inSecond));
    }

    private static String done(ServerPlayer player, StatsData data, KiAttackData made, KiAttackData first, KiAttackData second, Combined combined) {
        CombinedAttacks.put(player, made.getId(), combined, data.getTechniques().getUnlockedTechniques().keySet());
        NetworkHandler.sendToPlayer(new ProgressionSyncS2C(player), player);
        DMZZero.LOG.info("<{}> combined {} and {} into {}", player.getGameProfile().getName(), first.getId(), second.getId(), made.getId());
        player.displayClientMessage(Component.translatableWithFallback(K + "combined", "%s now has the power of %s.",
                TechniqueNames.realName(player, made.getId()), TechniqueNames.realName(player, second.getId())).withStyle(ChatFormatting.GOLD), true);
        return "combined";
    }

    private static boolean fits(Combined first, Combined second) {
        return TwinMath.fits(Combined.layers(first), Combined.layers(second), rules().limit());
    }

    private static boolean pays(StatsData data, int price) {
        if (data.getResources().getTrainingPointsExact() < price) return false;
        if (price > 0) data.getResources().removeTrainingPoints(price);
        return true;
    }

    private static boolean reserved(String id) {
        return PredefinedTechniques.REGISTRY.containsKey(id) || PredefinedTechniques.STRIKE_REGISTRY.containsKey(id) || PredefinedTechniques.EVASION_REGISTRY.containsKey(id);
    }

    private static String name(String wanted) {
        String name = wanted.trim();
        if (name.isEmpty()) return "New Skill";
        return name.length() > MAX_NAME ? name.substring(0, MAX_NAME) : name;
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        WAITS.clear();
        testRules = null;
    }
}
