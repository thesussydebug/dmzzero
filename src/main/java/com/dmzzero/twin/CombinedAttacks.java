package com.dmzzero.twin;

import com.dmzzero.DMZZero;
import com.dmzzero.callout.TechniqueNames;
import com.dmzzero.charge.OwnKi;
import com.dmzzero.cooldown.CooldownList;
import com.dmzzero.fusion.FusionMoments;
import com.dmzzero.mixin.KiProjectileAccess;
import com.dmzzero.network.CombinedS2C;
import com.dmzzero.network.TwinChannel;
import com.dragonminez.common.events.DMZEvent;
import com.dragonminez.common.init.entities.ki.AbstractKiProjectile;
import com.dragonminez.common.stats.StatsCapability;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.stats.StatsProvider;
import com.dragonminez.common.stats.character.Cooldowns;
import com.dragonminez.common.stats.techniques.KiAttackData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;
import java.util.Set;

@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID)
public final class CombinedAttacks {
    private static final String ROOT = "dmzzero";
    private static final String COMBINED = "combined";

    private CombinedAttacks() {
    }

    public static Combined of(Player player, String id) {
        CompoundTag usable = usable(player);
        return id != null && usable.contains(id, Tag.TAG_COMPOUND) ? Combined.load(usable.getCompound(id)) : null;
    }

    static void put(ServerPlayer player, String id, Combined combined, Set<String> known) {
        CompoundTag saved = saved(player);
        dropUnknown(saved, known);
        saved.put(id, combined.save());
        store(player, saved);
    }

    public static void prune(ServerPlayer player, StatsData data) {
        CompoundTag saved = saved(player);
        if (data.getStatus().isFused() || !dropUnknown(saved, data.getTechniques().getUnlockedTechniques().keySet())) return;
        store(player, saved);
    }

    private static boolean dropUnknown(CompoundTag saved, Set<String> known) {
        List<String> gone = saved.getAllKeys().stream().filter(id -> !known.contains(id)).toList();
        gone.forEach(saved::remove);
        return !gone.isEmpty();
    }

    private static CompoundTag usable(Player player) {
        CompoundTag own = saved(player);
        ServerPlayer partner = player instanceof ServerPlayer leader ? sharing(leader) : null;
        if (partner == null) return own;
        CompoundTag both = new CompoundTag();
        for (CompoundTag saved : List.of(saved(partner), own)) saved.getAllKeys().forEach(id -> both.put(id, saved.get(id)));
        return both;
    }

    private static ServerPlayer sharing(ServerPlayer player) {
        StatsData data = StatsProvider.get(StatsCapability.INSTANCE, player).orElse(null);
        return data == null || data.getFusedData() == null ? null : FusionMoments.partnerOf(player, data);
    }

    private static CompoundTag saved(Player player) {
        return player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getCompound(ROOT).getCompound(COMBINED);
    }

    private static void store(ServerPlayer player, CompoundTag saved) {
        CompoundTag persisted = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        CompoundTag root = persisted.getCompound(ROOT);
        root.put(COMBINED, saved);
        persisted.put(ROOT, root);
        player.getPersistentData().put(Player.PERSISTED_NBT_TAG, persisted);
        sync(player);
    }

    public static void sync(ServerPlayer player) {
        CompoundTag usable = usable(player);
        TwinChannel.send(player, CombinedS2C.FORGET);
        for (String id : usable.getAllKeys()) TwinChannel.send(player, new CombinedS2C(id, usable.getCompound(id)));
    }

    public static KiAttackData shaped(LivingEntity owner, KiAttackData attack) {
        if (!(owner instanceof ServerPlayer player) || attack instanceof ShapedAttack) return attack;
        Combined combined = of(player, attack.getId());
        return combined == null || combined.shape().isEmpty() ? attack : new ShapedAttack(attack, combined.shape());
    }

    public static void keepId(LivingEntity owner, ShapedAttack attack) {
        if (!(owner instanceof ServerPlayer player)) return;
        OwnKi.charging(player, attack.getId()).stream().filter(shot -> shot.tickCount == 0)
                .forEach(shot -> ((KiProjectileAccess) shot).dmzzero$setTechniqueId(attack.combinedId(), false));
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || !(event.getEntity() instanceof AbstractKiProjectile shot) || !(shot.getOwner() instanceof ServerPlayer player)) return;
        String charging = StatsProvider.get(StatsCapability.INSTANCE, player).map(data -> data.getTechniques().getChargingTechniqueId()).orElse(null);
        Combined combined = of(player, charging);
        if (combined != null && !combined.shape().isEmpty() && combined.shape().equals(shot.getTechniqueId())) TechniqueNames.name(player, shot, charging);
    }

    @SubscribeEvent
    public static void onCreated(DMZEvent.CharacterCreatedEvent event) {
        prune(event.getPlayer(), event.getStatsData());
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) sync(player);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onKiFire(DMZEvent.KiAttackFireEvent event) {
        if (event.getPlayer() instanceof ServerPlayer player && event.getKiAttack() != null) {
            shareCooldown(player, event.getStatsData(), event.getKiAttack().getId(), event.getCooldownTicks());
        }
    }

    private static void shareCooldown(ServerPlayer player, StatsData data, String fired, int ticks) {
        Combined own = of(player, fired);
        if (own != null) own.sources().forEach(id -> cool(data, id, ticks));
        CompoundTag usable = usable(player);
        for (String id : usable.getAllKeys()) {
            Combined combined = Combined.load(usable.getCompound(id));
            if (combined != null && combined.sources().contains(fired)) cool(data, id, ticks);
        }
    }

    private static void cool(StatsData data, String id, int ticks) {
        if (!data.getTechniques().getUnlockedTechniques().containsKey(id)) return;
        Cooldowns cooldowns = data.getCooldowns();
        String key = CooldownList.TECHNIQUE + id;
        cooldowns.setCooldown(key, Math.max(ticks, cooldowns.getCooldown(key)));
    }
}
