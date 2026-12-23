package com.dmzzero.client;

import com.dmzzero.ZeroConfig;
import com.dmzzero.callout.TechniqueNames;
import com.dmzzero.network.CombineC2S;
import com.dmzzero.network.TwinChannel;
import com.dmzzero.twin.CombineCraft;
import com.dmzzero.twin.TwinMath;
import com.dmzzero.twin.TwinRules;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.stats.techniques.KiAttackData;
import com.dragonminez.common.stats.techniques.TechniqueData;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;

public final class CombinePicks {
    private CombinePicks() {
    }

    static boolean joining() {
        Minecraft mc = Minecraft.getInstance();
        return mc.getConnection() != null && TwinChannel.CHANNEL.isRemotePresent(mc.getConnection().getConnection())
                && ZeroConfig.read(ZeroConfig.SERVER.twinBeam, false);
    }

    private static boolean creating() {
        return joining() && ZeroConfig.read(ZeroConfig.SERVER.twinCreate, false);
    }

    static KiAttackData known(String id) {
        StatsData stats = KiBlastKeys.stats();
        return stats != null && stats.getTechniques().getUnlockedTechniques().get(id) instanceof KiAttackData attack ? attack : null;
    }

    public static List<String> firsts() {
        return creating() ? choices(attack -> TwinRules.shapes(attack) && !seconds(attack.getId()).isEmpty()) : List.of();
    }

    public static List<String> seconds(String first) {
        return creating() ? choices(attack -> TwinRules.joins(attack) && !attack.getId().equals(first) && fits(first, attack.getId())) : List.of();
    }

    private static List<String> choices(Predicate<TechniqueData> wanted) {
        StatsData stats = KiBlastKeys.stats();
        return stats == null ? List.of() : stats.getTechniques().getUnlockedTechniques().values().stream().filter(wanted)
                .sorted(Comparator.comparing(CombinePicks::name)).map(TechniqueData::getId).toList();
    }

    private static boolean fits(String first, String second) {
        return TwinMath.fits(CombinedStats.layers(first), CombinedStats.layers(second), ZeroConfig.read(ZeroConfig.SERVER.twinLimit, 1));
    }

    static String name(TechniqueData attack) {
        return Callouts.readable(attack.getName(), attack.getId());
    }

    static String pairName(KiAttackData first, KiAttackData second) {
        Component known = TechniqueNames.knownPair(first.getId(), second.getId());
        return known != null ? known.getString() : name(second) + " " + name(first);
    }

    static void create(String name, KiAttackData first, KiAttackData second, int inside, int edge, int outline) {
        send(new CombineCraft.Order(name, first.getId(), second.getId(), inside, edge, outline));
    }

    public static void add(String name, KiAttackData second) {
        send(new CombineCraft.Order(name, "", second.getId(), 0, 0, 0));
    }

    private static void send(CombineCraft.Order order) {
        TwinChannel.CHANNEL.sendToServer(new CombineC2S(order));
    }
}
