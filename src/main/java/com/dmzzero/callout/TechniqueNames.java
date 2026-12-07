package com.dmzzero.callout;

import com.dmzzero.DMZZero;
import com.dmzzero.ZeroConfig;
import com.dragonminez.common.init.entities.ki.AbstractKiProjectile;
import com.dragonminez.common.stats.StatsCapability;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.stats.StatsProvider;
import com.dragonminez.common.stats.techniques.TechniqueData;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID)
public final class TechniqueNames {
    private static int named;
    private static AbstractKiProjectile lastNamed;
    private static int seen;
    private static AbstractKiProjectile lastSeen;

    private TechniqueNames() {
    }

    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || event.loadedFromDisk() || !(event.getEntity() instanceof AbstractKiProjectile proj)) return;
        seen++;
        lastSeen = proj;
        if (!ZeroConfig.SERVER.techniqueNames.get() || proj.hasCustomName()) return;
        if (!(proj.getOwner() instanceof ServerPlayer owner)) return;
        Component name = calledOut(owner, proj.getTechniqueId());
        if (name == null) return;
        proj.setCustomName(name);
        proj.setCustomNameVisible(false);
        named++;
        lastNamed = proj;
    }

    public static AbstractKiProjectile lastNamed() {
        return lastNamed;
    }

    public static int seen() {
        return seen;
    }

    public static String lastSeen() {
        AbstractKiProjectile p = lastSeen;
        if (p == null) return "none";
        return p.getClass().getSimpleName() + " id=" + p.getTechniqueId() + " owner=" + (p.getOwner() == null ? "null" : p.getOwner().getName().getString())
                + " named=" + p.hasCustomName() + " at " + p.blockPosition();
    }

    private static Component calledOut(ServerPlayer owner, String techniqueId) {
        String cry = BattleCries.of(owner, techniqueId);
        return cry != null ? Component.literal(cry) : shown(nameOf(owner, techniqueId));
    }

    private static Component shown(String name) {
        if (CalloutMath.isNameKey(name)) return Component.translatable(name);
        String clean = CalloutMath.clean(name);
        return clean == null ? null : Component.literal(clean);
    }

    public static Component realName(Player owner, String techniqueId) {
        String name = nameOf(owner, techniqueId);
        Component shown = name == null ? null : shown(name);
        return shown != null ? shown : Component.literal(techniqueId);
    }

    public static String nameOf(Player owner, String techniqueId) {
        if (techniqueId == null || techniqueId.isEmpty()) return null;
        StatsData d = StatsProvider.get(StatsCapability.INSTANCE, owner).orElse(null);
        if (d == null) return null;
        TechniqueData t = d.getTechniques().getUnlockedTechniques().get(techniqueId);
        return t == null ? null : t.getName();
    }

    public static int named() {
        return named;
    }
}
