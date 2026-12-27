package com.dmzzero.chamber;

import com.dmzzero.DMZZero;
import com.dmzzero.ZeroConfig;
import com.dmzzero.chamber.TrainingMath.Beaten;
import com.dmzzero.chamber.TrainingMath.Id;
import com.dmzzero.chamber.TrainingMath.QuestPlace;
import com.dmzzero.command.ZeroCommand;
import com.dmzzero.compat.DmzUltra;
import com.dmzzero.mixin.ItemEntityAccess;
import com.dmzzero.mixin.MobAccess;
import com.dmzzero.network.TrainingMenuS2C;
import com.dmzzero.network.ZeroNetwork;
import com.dmzzero.rival.RivalShadows;
import com.dragonminez.common.config.ConfigManager;
import com.dragonminez.common.init.entities.ai.AiTierResolver;
import com.dragonminez.common.network.NetworkHandler;
import com.dragonminez.common.network.S2C.StatsSyncS2C;
import com.dragonminez.common.quest.Difficulty;
import com.dragonminez.common.quest.PlayerQuestData;
import com.dragonminez.common.quest.Quest;
import com.dragonminez.common.quest.QuestObjective;
import com.dragonminez.common.quest.QuestRegistry;
import com.dragonminez.common.quest.QuestService;
import com.dragonminez.common.quest.Saga;
import com.dragonminez.common.quest.objectives.KillObjective;
import com.dragonminez.common.stats.StatsCapability;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.stats.StatsProvider;
import com.dragonminez.common.stats.character.Cooldowns;
import com.dragonminez.server.world.dimension.HTCDimension;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.ChatFormatting;
import net.minecraft.SharedConstants;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.WitherSkull;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.EntityMobGriefingEvent;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.living.LivingExperienceDropEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;

@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID)
public final class Training {
    public static final String TAG = "dmzzero_training";
    private static final String COPY_QUEST_KEY = "dmzzero_training";
    private static final String COPY_TEAM = COPY_QUEST_KEY;
    private static final String SHOOTER_NAME_JSON = "dmzzero_training_shot";
    private static final String DMZ_QUEST_KI = "dmz_quest_ki";
    private static final String SPARKING_NAMESPACE = "dmzsparking";
    private static final String ROOT = "dmzzero";
    private static final String LOG = "trainingLog";
    private static final String LAST_FOUGHT = "trainingLast";
    private static final int MENU_COOLDOWN = 10;
    private static final int FIGHT_COOLDOWN = 20;
    private static final int AIM_EVERY = 20;
    private static final double AHEAD = 8.0;
    private static final double CLOSE = 3.0;
    private static final int STANDING_SPOT_SEARCH_HEIGHT = 6;
    private static final double UNARMED_MELEE = 1.0;
    private static final long DEATH_REMEMBERED_TICKS = 2L;
    private static final double LOOT_RADIUS = 4.0;

    private static final Map<UUID, CopiesOut> COPIES_OUT_BY_TRAINEE = new HashMap<>();
    private static final Map<UUID, Long> LAST_MENU = new HashMap<>();
    private static final Map<UUID, Long> LAST_FIGHT = new HashMap<>();
    private static final Set<UUID> TOLD_ULTRA = new HashSet<>();
    private static final List<Death> RECENT_DEATHS = new ArrayList<>();
    private static int spawned;
    private static int knockouts;

    private Training() {
    }

    private record CopiesOut(ResourceKey<Level> level, Set<UUID> ids) {
    }

    private record Death(ResourceKey<Level> level, Vec3 at, long tick, boolean ofCopy) {
    }

    private enum Spawn { MADE, FAILED, VANILLA_REMOVES_ON_PEACEFUL }

    public record Opponent(Id id, EntityType<?> type, double health, double melee, double ki, int aiTier, boolean noTransform,
                           int variant, int count, String saga, String quest, int times) {
    }

    public record Result(String reason, int made, Component line) {
    }

    private static StatsData stats(ServerPlayer p) {
        return StatsProvider.get(StatsCapability.INSTANCE, p).orElse(null);
    }

    public static boolean on() {
        return ZeroConfig.read(ZeroConfig.SERVER.training, false) && zeroTrains();
    }

    public static boolean zeroTrains() {
        return TrainingMath.zeroTrains(DmzUltra.hasChamberTraining(), ZeroConfig.read(ZeroConfig.SERVER.trainingWithUltra, TrainingOwner.ULTRA));
    }

    public static boolean isCopy(Entity e) {
        return !(e instanceof Player) && e.getPersistentData().contains(TAG);
    }

    public static List<String> storyOrder() {
        Map<String, String> follows = new HashMap<>();
        QuestRegistry.getAllSagas().forEach((id, saga) -> follows.put(id, saga.getRequirements() == null ? null : saga.getRequirements().previousSagaId()));
        return TrainingMath.story(follows);
    }

    public static List<Opponent> sagaBosses(ServerPlayer player) {
        List<Opponent> out = new ArrayList<>();
        StatsData data = stats(player);
        PlayerQuestData quests = data == null ? null : data.getPlayerQuestData();
        if (quests == null) return out;
        List<String> sagaOrder = storyOrder();
        Map<String, QuestPlace> places = questPlaces(sagaOrder);
        List<String> finished = TrainingMath.inStoryOrder(quests.getCompletedQuestIds(), places);
        int most = ZeroConfig.SERVER.trainingMaxOpponents.get();
        Set<String> seen = new HashSet<>();
        for (String questId : finished) {
            Quest quest = QuestRegistry.getQuest(questId);
            if (quest == null) continue;
            QuestPlace place = places.get(questId);
            String saga = place != null ? sagaOrder.get(place.saga()) : null;
            out.addAll(bossesOf(quest, questId, saga, quests, most, seen));
        }
        return out;
    }

    private static Map<String, QuestPlace> questPlaces(List<String> sagaOrder) {
        Map<String, QuestPlace> places = new HashMap<>();
        for (int s = 0; s < sagaOrder.size(); s++) {
            Saga saga = QuestRegistry.getSaga(sagaOrder.get(s));
            if (saga == null) continue;
            List<Quest> list = saga.getQuests();
            for (int q = 0; q < list.size(); q++) places.put(saga.getId() + ":" + list.get(q).getId(), new QuestPlace(s, q));
        }
        return places;
    }

    private static List<Opponent> bossesOf(Quest quest, String questId, String saga, PlayerQuestData quests, int most, Set<String> seen) {
        List<Opponent> out = new ArrayList<>();
        List<QuestObjective> objectives = quest.getObjectives();
        for (int i = 0; i < objectives.size(); i++) {
            if (!(objectives.get(i) instanceof KillObjective kill)) continue;
            EntityType<?> type = kill.resolveEntityType();
            if (type == null || !seen.add(ForgeRegistries.ENTITY_TYPES.getKey(type) + "@" + Math.round(kill.getHealth()))) continue;
            int tier = kill.getAiTier() > 0 ? kill.getAiTier() : AiTierResolver.storyTier(quests.getDifficulty(), type);
            out.add(new Opponent(new Id(TrainingMath.QUEST, questId, i), type, kill.getHealth(), kill.getMeleeDamage(), kill.getKiDamage(),
                    tier, !kill.isCanTransform(), kill.getTextureVariant(), Math.max(1, Math.min(kill.getCount(), most)), saga,
                    quest.getTitle() == null ? "" : quest.getTitle(), 0));
        }
        return out;
    }

    public static List<Beaten> log(ServerPlayer player) {
        ListTag list = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getCompound(ROOT).getList(LOG, Tag.TAG_COMPOUND);
        List<Beaten> out = new ArrayList<>(list.size());
        for (int i = 0; i < list.size(); i++) {
            CompoundTag t = list.getCompound(i);
            out.add(new Beaten(t.getString("id"), t.getDouble("hp"), t.getDouble("melee"), t.getDouble("ki"), Math.max(1, t.getInt("times"))));
        }
        return out;
    }

    public static void saveLog(ServerPlayer player, List<Beaten> log) {
        ListTag list = new ListTag();
        for (Beaten e : log) {
            CompoundTag t = new CompoundTag();
            t.putString("id", e.id());
            t.putDouble("hp", e.health());
            t.putDouble("melee", e.melee());
            t.putDouble("ki", e.ki());
            t.putInt("times", e.times());
            list.add(t);
        }
        CompoundTag persisted = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        CompoundTag root = persisted.getCompound(ROOT);
        root.put(LOG, list);
        persisted.put(ROOT, root);
        player.getPersistentData().put(Player.PERSISTED_NBT_TAG, persisted);
    }

    public static String lastFought(ServerPlayer player) {
        return player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getCompound(ROOT).getString(LAST_FOUGHT);
    }

    private static void rememberLast(ServerPlayer player, String id) {
        CompoundTag persisted = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        CompoundTag root = persisted.getCompound(ROOT);
        root.putString(LAST_FOUGHT, id);
        persisted.put(ROOT, root);
        player.getPersistentData().put(Player.PERSISTED_NBT_TAG, persisted);
    }

    public static List<Opponent> beaten(ServerPlayer player) {
        List<Opponent> out = new ArrayList<>();
        for (Beaten e : log(player)) {
            ResourceLocation key = ResourceLocation.tryParse(e.id());
            EntityType<?> type = key == null ? null : ForgeRegistries.ENTITY_TYPES.getValue(key);
            if (type == null || !key.equals(ForgeRegistries.ENTITY_TYPES.getKey(type))) continue;
            out.add(new Opponent(new Id(TrainingMath.KILL, e.id(), 0), type, e.health(), e.melee(), e.ki(), 0, false, -1, 1, null, "", e.times()));
        }
        return out;
    }

    static boolean loggable(LivingEntity dead) {
        if (!(dead instanceof Mob) || isCopy(dead) || dead.getPersistentData().contains(RivalShadows.TAG)) return false;
        if (dead instanceof OwnableEntity pet && pet.getOwnerUUID() != null) return false;
        ResourceLocation id = ForgeRegistries.ENTITY_TYPES.getKey(dead.getType());
        return id != null && !isSparkingFighter(id);
    }

    private static boolean isSparkingFighter(ResourceLocation id) {
        return SPARKING_NAMESPACE.equals(id.getNamespace());
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onKill(LivingDeathEvent event) {
        LivingEntity dead = event.getEntity();
        if (event.isCanceled() || dead.level().isClientSide() || !on() || !loggable(dead)) return;
        Entity source = event.getSource().getEntity();
        if (source instanceof Projectile p && p.getOwner() != null) source = p.getOwner();
        if (!(source instanceof ServerPlayer player)) return;
        double melee = dead.getAttribute(Attributes.ATTACK_DAMAGE) == null ? UNARMED_MELEE : dead.getAttributeValue(Attributes.ATTACK_DAMAGE);
        double ki = dead.getPersistentData().contains(DMZ_QUEST_KI) ? dead.getPersistentData().getDouble(DMZ_QUEST_KI) : melee;
        String id = String.valueOf(ForgeRegistries.ENTITY_TYPES.getKey(dead.getType()));
        saveLog(player, TrainingMath.add(log(player), new Beaten(id, dead.getMaxHealth(), melee, ki, 1)));
    }

    public static Opponent find(ServerPlayer player, String idText) {
        Id id = Id.parse(idText);
        if (id == null) return null;
        for (Opponent o : TrainingMath.QUEST.equals(id.kind()) ? sagaBosses(player) : beaten(player)) {
            if (o.id().equals(id)) return o;
        }
        return null;
    }

    public static List<LivingEntity> opponents(ServerPlayer player) {
        CopiesOut out = COPIES_OUT_BY_TRAINEE.get(player.getUUID());
        if (out == null) return List.of();
        List<LivingEntity> alive = loadedAndAlive(player, out);
        forgetUnloadedCopies(out, alive);
        if (out.ids().isEmpty()) COPIES_OUT_BY_TRAINEE.remove(player.getUUID());
        return alive;
    }

    private static List<LivingEntity> loadedAndAlive(ServerPlayer player, CopiesOut out) {
        ServerLevel level = player.server.getLevel(out.level());
        List<LivingEntity> alive = new ArrayList<>();
        if (level == null) return alive;
        for (UUID id : out.ids()) {
            if (level.getEntity(id) instanceof LivingEntity e && e.isAlive()) alive.add(e);
        }
        return alive;
    }

    private static void forgetUnloadedCopies(CopiesOut out, List<LivingEntity> alive) {
        out.ids().removeIf(id -> alive.stream().noneMatch(e -> e.getUUID().equals(id)));
    }

    public static int clear(ServerPlayer player) {
        List<LivingEntity> all = opponents(player);
        all.forEach(Entity::discard);
        COPIES_OUT_BY_TRAINEE.remove(player.getUUID());
        return all.size();
    }

    private static Result refuse(String reason, String key, String english, Object... args) {
        return new Result(reason, 0, Component.translatableWithFallback(key, english, args).withStyle(ChatFormatting.GRAY));
    }

    static Result blocked(ServerPlayer player) {
        if (!zeroTrains()) {
            return refuse("ultra", "message.dmzzero.training.ultra", "This server uses DMZ Ultra's Time Chamber training: press %s in the Time Chamber.",
                    Component.keybind(DmzUltra.CHAMBER_KEY));
        }
        if (!ZeroConfig.SERVER.training.get()) {
            return refuse("off", "message.dmzzero.training.off", "Time Chamber training is off on this server.");
        }
        StatsData data = stats(player);
        if (!player.isAlive() || player.isSpectator() || data == null || !data.getStatus().isHasCreatedCharacter()) {
            return refuse("cannot", "message.dmzzero.training.cannot", "You can't train right now.");
        }
        if (ZeroConfig.SERVER.trainingOnlyInChamber.get() && !ChamberDepths.inChamber(player)) {
            return refuse("not_here", "message.dmzzero.training.not_here", "Training copies only come in the Time Chamber.");
        }
        return null;
    }

    private static boolean cooling(Map<UUID, Long> last, ServerPlayer player, int ticks) {
        long now = player.server.getTickCount();
        Long was = last.get(player.getUUID());
        if (was != null && now - was < ticks && now >= was) return true;
        last.put(player.getUUID(), now);
        return false;
    }

    public static Result fight(ServerPlayer player, String idText) {
        Opponent o = find(player, idText);
        return fight(player, idText, o == null ? 1 : o.count());
    }

    public static Result fight(ServerPlayer player, String idText, int wanted) {
        Result no = blocked(player);
        if (no != null) return no;
        if (cooling(LAST_FIGHT, player, FIGHT_COOLDOWN)) {
            return refuse("cooldown", "message.dmzzero.training.cooldown", "Catch your breath first.");
        }
        Opponent o = find(player, idText);
        if (o == null) return refuse("unknown", "message.dmzzero.training.unknown", "You haven't fought that one yet.");
        int most = ZeroConfig.SERVER.trainingMaxOpponents.get();
        int room = most - opponents(player).size();
        if (room <= 0) {
            return refuse("full", "message.dmzzero.training.full", "%s training copies are out already. Beat them or send them away first.", most);
        }
        ServerLevel level = player.serverLevel();
        Difficulty difficulty = questDifficulty(player);
        CopiesOut out = copiesOutIn(player, level);
        int made = 0;
        boolean peaceful = false;
        int count = Math.min(Math.max(1, wanted), room);
        for (int i = 0; i < count; i++) {
            Spawn spawn = spawnCopy(level, player, o, difficulty, out, i);
            if (spawn == Spawn.MADE) made++;
            else if (spawn == Spawn.VANILLA_REMOVES_ON_PEACEFUL) peaceful = true;
        }
        if (out.ids().isEmpty()) COPIES_OUT_BY_TRAINEE.remove(player.getUUID());
        if (made == 0 && peaceful) {
            return refuse("peaceful", "message.dmzzero.training.peaceful", "Monsters can't appear on Peaceful. Raise the difficulty to train against them.");
        }
        if (made == 0) return refuse("no_room", "message.dmzzero.training.no_room", "Your opponent couldn't appear here.");
        spawned += made;
        rememberLast(player, o.id().text());
        DMZZero.LOG.info("[Training] {} trains against {} x{} ({} HP).", player.getGameProfile().getName(), o.id().text(), made, Math.round(o.health()));
        return new Result("ok", made, fightLine(o, wanted, room, made).copy().withStyle(ChatFormatting.AQUA));
    }

    private static Difficulty questDifficulty(ServerPlayer player) {
        StatsData data = stats(player);
        return data == null || data.getPlayerQuestData() == null ? Difficulty.NORMAL : data.getPlayerQuestData().getDifficulty();
    }

    private static CopiesOut copiesOutIn(ServerPlayer player, ServerLevel level) {
        CopiesOut out = COPIES_OUT_BY_TRAINEE.computeIfAbsent(player.getUUID(), k -> new CopiesOut(level.dimension(), new LinkedHashSet<>()));
        if (out.level().equals(level.dimension())) return out;
        clear(player);
        CopiesOut here = new CopiesOut(level.dimension(), new LinkedHashSet<>());
        COPIES_OUT_BY_TRAINEE.put(player.getUUID(), here);
        return here;
    }

    private static Spawn spawnCopy(ServerLevel level, ServerPlayer player, Opponent o, Difficulty difficulty, CopiesOut out, int index) {
        Entity e = o.type().create(level);
        if (!(e instanceof LivingEntity living) || e instanceof Player) {
            if (e != null) e.discard();
            return Spawn.FAILED;
        }
        if (vanillaRemovesOnPeaceful(living, level)) {
            e.discard();
            return Spawn.VANILLA_REMOVES_ON_PEACEFUL;
        }
        BlockPos at = spotInFront(level, player, index, living);
        living.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, player.getYRot() + 180.0F, 0.0F);
        markAsCopy(living, player, o, difficulty);
        if (living instanceof Mob mob) {
            mob.finalizeSpawn(level, level.getCurrentDifficultyAt(at), MobSpawnType.COMMAND, null, null);
            mob.setPersistenceRequired();
            mob.setTarget(player);
        }
        out.ids().add(living.getUUID());
        if (level.addFreshEntity(living)) return Spawn.MADE;
        out.ids().remove(living.getUUID());
        return Spawn.FAILED;
    }

    private static boolean vanillaRemovesOnPeaceful(LivingEntity living, ServerLevel level) {
        return living instanceof MobAccess m && m.dmzzero$despawnsInPeaceful() && level.getDifficulty() == net.minecraft.world.Difficulty.PEACEFUL;
    }

    private static Component fightLine(Opponent o, int wanted, int room, int made) {
        Component name = Component.translatable(o.type().getDescriptionId());
        if (wanted > room && made == room) {
            return Component.translatableWithFallback("message.dmzzero.training.fight_limit", "Training: %s x%s, your limit. Fight!", name, made);
        }
        if (made > 1) return Component.translatableWithFallback("message.dmzzero.training.fight_many", "Training: %s x%s. Fight!", name, made);
        return Component.translatableWithFallback("message.dmzzero.training.fight", "Training: %s. Fight!", name);
    }

    private static void markAsCopy(LivingEntity living, ServerPlayer player, Opponent o, Difficulty difficulty) {
        CompoundTag p = living.getPersistentData();
        p.putString(TAG, player.getStringUUID());
        p.putString(QuestService.QUEST_KEY_TAG, COPY_QUEST_KEY);
        p.putString(QuestService.QUEST_OWNER_TAG, player.getStringUUID());
        p.putString(QuestService.QUEST_TEAM_TAG, COPY_TEAM);
        if (difficulty != Difficulty.NORMAL) p.putString("dmz_difficulty", difficulty.name());
        p.putDouble("dmz_quest_hp", Math.max(1.0, o.health()));
        p.putDouble("dmz_quest_melee", Math.max(0.0, o.melee()));
        p.putDouble(DMZ_QUEST_KI, Math.max(0.0, o.ki()));
        if (o.variant() >= 0) p.putInt("dmz_quest_texture_variant", o.variant());
        p.putInt("dmz_quest_ai_tier", o.aiTier() > 0 ? o.aiTier() : AiTierResolver.storyTier(difficulty, o.type()));
        if (o.noTransform()) p.putBoolean("dmz_quest_no_transform", true);
    }

    private static BlockPos spotInFront(ServerLevel level, ServerPlayer player, int index, LivingEntity body) {
        for (double distance : new double[]{AHEAD, CLOSE}) {
            double[] xz = TrainingMath.inFront(player.getX(), player.getZ(), player.getYRot(), distance, index);
            BlockPos at = BlockPos.containing(xz[0], player.getY(), xz[1]);
            if (level.isPositionEntityTicking(at)) return loadedStandingSpotNear(level, at, body);
        }
        return player.blockPosition();
    }

    private static BlockPos loadedStandingSpotNear(ServerLevel level, BlockPos at, LivingEntity body) {
        int height = Math.max(1, (int) Math.ceil(body.getBbHeight()));
        for (int dy = 0; dy <= STANDING_SPOT_SEARCH_HEIGHT; dy++) {
            for (int sign : new int[]{1, -1}) {
                BlockPos p = at.above(dy * sign);
                if (level.hasChunkAt(p) && hasRoom(level, p, height) && blocksMovement(level, p.below())) return p;
            }
        }
        return at;
    }

    private static boolean hasRoom(ServerLevel level, BlockPos feet, int height) {
        for (int h = 0; h < height; h++) {
            if (blocksMovement(level, feet.above(h))) return false;
        }
        return true;
    }

    private static boolean blocksMovement(ServerLevel level, BlockPos pos) {
        return !level.getBlockState(pos).getCollisionShape(level, pos).isEmpty();
    }

    public static Component trainer(DamageSource source) {
        for (Entity e : new Entity[]{source.getEntity(), source.getDirectEntity()}) {
            Component name = e instanceof Projectile shot ? shooterOf(shot) : copyName(e);
            if (name != null) return name;
        }
        return null;
    }

    private static Component copyName(Entity e) {
        return e instanceof LivingEntity && isCopy(e) ? e.getDisplayName() : null;
    }

    private static Component shooterOf(Projectile shot) {
        if (shot.getOwner() != null) return copyName(shot.getOwner());
        return rememberedShooter(shot);
    }

    private static Component rememberedShooter(Projectile shot) {
        CompoundTag data = shot.getPersistentData();
        return data.contains(SHOOTER_NAME_JSON) ? Component.Serializer.fromJson(data.getString(SHOOTER_NAME_JSON)) : null;
    }

    private static void rememberShooter(Projectile shot) {
        Component name = copyName(shot.getOwner());
        if (name != null) shot.getPersistentData().putString(SHOOTER_NAME_JSON, Component.Serializer.toJson(name));
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onLoss(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        Component name = trainer(event.getSource());
        StatsData data = name == null ? null : stats(player);
        if (data == null) return;
        event.setCanceled(true);
        knockDown(player, data);
        clear(player);
        knockouts++;
        player.displayClientMessage(Component.translatableWithFallback("message.dmzzero.training.lost", "%s knocked you out. Training's over.", name)
                .withStyle(ChatFormatting.RED), true);
    }

    private static void knockDown(ServerPlayer player, StatsData data) {
        player.setHealth(1f);
        int ticks = Math.max(1, ConfigManager.getCombatConfig().getKnockdownDurationSeconds()) * SharedConstants.TICKS_PER_SECOND;
        data.getStatus().setKnockedDown(true);
        data.getCooldowns().setCooldown(Cooldowns.KNOCKDOWN_DURATION, ticks);
        data.getCooldowns().setCooldown(Cooldowns.KNOCKDOWN_INVULN, ticks);
        if (player.connection != null) NetworkHandler.sendToTrackingEntityAndSelf(new StatsSyncS2C(player), player);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onCopyDeath(LivingDeathEvent event) {
        LivingEntity dead = event.getEntity();
        if (dead.level().isClientSide() || !isCopy(dead)) return;
        long now = dead.level().getGameTime();
        forgetOldDeaths(now);
        RECENT_DEATHS.add(new Death(dead.level().dimension(), dead.position(), now, true));
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onRealDeath(LivingDeathEvent event) {
        LivingEntity dead = event.getEntity();
        if (RECENT_DEATHS.isEmpty() || event.isCanceled() || dead.level().isClientSide() || isCopy(dead)) return;
        long now = dead.level().getGameTime();
        forgetOldDeaths(now);
        if (!RECENT_DEATHS.isEmpty()) RECENT_DEATHS.add(new Death(dead.level().dimension(), dead.position(), now, false));
    }

    private static void forgetOldDeaths(long now) {
        RECENT_DEATHS.removeIf(d -> now - d.tick() > DEATH_REMEMBERED_TICKS);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onPlayerDeath(LivingDeathEvent event) {
        if (!event.isCanceled() && event.getEntity() instanceof ServerPlayer player) clear(player);
    }

    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide()) return;
        Entity e = event.getEntity();
        if (e instanceof ItemEntity || e instanceof ExperienceOrb) {
            if (isCopyLoot(e, event.getLevel())) event.setCanceled(true);
            return;
        }
        if (e instanceof Projectile shot) {
            if (!COPIES_OUT_BY_TRAINEE.isEmpty()) rememberShooter(shot);
            return;
        }
        if (!isCopy(e)) {
            if (!carriesTrainingQuestKey(e)) return;
            adoptTransformedForm(e, event);
        }
        if (!hasTraineeHere(e, event.getLevel())) event.setCanceled(true);
    }

    private static boolean isCopyLoot(Entity drop, Level level) {
        if (RECENT_DEATHS.isEmpty() || droppedBySomeone(drop)) return false;
        forgetOldDeaths(level.getGameTime());
        Death nearest = nearestDeathPreferringReal(level.dimension(), drop.position());
        return nearest != null && nearest.ofCopy();
    }

    private static boolean droppedBySomeone(Entity drop) {
        return drop instanceof ItemEntityAccess item && item.dmzzero$thrower() != null;
    }

    private static Death nearestDeathPreferringReal(ResourceKey<Level> dimension, Vec3 at) {
        Death nearest = null;
        for (Death d : RECENT_DEATHS) {
            if (!d.level().equals(dimension) || !d.at().closerThan(at, LOOT_RADIUS)) continue;
            double distance = d.at().distanceToSqr(at);
            if (nearest == null || distance < nearest.at().distanceToSqr(at) || distance == nearest.at().distanceToSqr(at) && !d.ofCopy()) nearest = d;
        }
        return nearest;
    }

    private static boolean carriesTrainingQuestKey(Entity e) {
        return COPY_QUEST_KEY.equals(e.getPersistentData().getString(QuestService.QUEST_KEY_TAG));
    }

    private static void adoptTransformedForm(Entity form, EntityJoinLevelEvent event) {
        CompoundTag data = form.getPersistentData();
        data.putString(TAG, data.getString(QuestService.QUEST_OWNER_TAG));
        CopiesOut out = COPIES_OUT_BY_TRAINEE.get(ownerOf(form));
        if (!event.loadedFromDisk() && out != null && out.level().equals(event.getLevel().dimension())) out.ids().add(form.getUUID());
    }

    private static boolean hasTraineeHere(Entity copy, Level level) {
        CopiesOut out = COPIES_OUT_BY_TRAINEE.get(ownerOf(copy));
        return out != null && out.level().equals(level.dimension()) && out.ids().contains(copy.getUUID());
    }

    @SubscribeEvent
    public static void onChangeTarget(LivingChangeTargetEvent event) {
        LivingEntity next = event.getNewTarget();
        if (next != null && isCopy(event.getEntity()) && !next.getUUID().equals(ownerOf(event.getEntity()))) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onAttack(LivingAttackEvent event) {
        boolean copyHitsCopy = isCopy(event.getEntity()) && trainer(event.getSource()) != null;
        if (copyHitsCopy || strayWither(event.getSource(), event.getEntity())) event.setCanceled(true);
    }

    private static boolean strayWither(DamageSource source, LivingEntity hurt) {
        return source.getEntity() instanceof WitherBoss wither && isCopy(wither) && !hurt.getUUID().equals(ownerOf(wither));
    }

    @SubscribeEvent
    public static void onGrief(EntityMobGriefingEvent event) {
        Entity by = event.getEntity();
        boolean copyShot = by instanceof Projectile shot && shooterOf(shot) != null;
        if (copyShot || isCopy(by)) event.setResult(Event.Result.DENY);
    }

    @SubscribeEvent
    public static void onImpact(ProjectileImpactEvent event) {
        if (!(event.getProjectile() instanceof WitherSkull skull) || skull.getOwner() != null || rememberedShooter(skull) == null) return;
        event.setImpactResult(ProjectileImpactEvent.ImpactResult.STOP_AT_CURRENT_NO_DAMAGE);
        skull.discard();
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.getServer().getTickCount() % AIM_EVERY != 0) return;
        for (UUID owner : COPIES_OUT_BY_TRAINEE.keySet()) {
            ServerPlayer player = event.getServer().getPlayerList().getPlayer(owner);
            if (player != null) aim(player);
        }
    }

    public static void aim(ServerPlayer player) {
        CopiesOut out = COPIES_OUT_BY_TRAINEE.get(player.getUUID());
        if (out == null) return;
        for (LivingEntity copy : loadedAndAlive(player, out)) {
            if (copy instanceof Mob mob && mob.getTarget() != player) mob.setTarget(player);
        }
    }

    private static UUID ownerOf(Entity e) {
        try {
            return UUID.fromString(e.getPersistentData().getString(TAG));
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }

    @SubscribeEvent
    public static void onDrops(LivingDropsEvent event) {
        if (isCopy(event.getEntity())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onExperience(LivingExperienceDropEvent event) {
        if (isCopy(event.getEntity())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        clear(player);
        if (!on() || !event.getTo().equals(HTCDimension.HTC_KEY)) return;
        player.sendSystemMessage(howToTrain(player));
    }

    private static Component howToTrain(ServerPlayer player) {
        Component link = Component.translatableWithFallback("message.dmzzero.training.link", "[Training]").withStyle(s -> s
                .withColor(ChatFormatting.AQUA).withUnderlined(true)
                .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/dmzzero training"))
                .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT,
                        Component.translatableWithFallback("message.dmzzero.training.link_hover", "Refight the bosses and mobs you've beaten"))));
        return ZeroNetwork.reachable(player)
                ? Component.translatableWithFallback("message.dmzzero.training.enter", "Press %s or click %s to refight a boss or mob you've beaten.",
                        Component.keybind("key.dmzzero.training"), link)
                : Component.translatableWithFallback("message.dmzzero.training.enter_chat", "Click %s to refight a boss or mob you've beaten.", link);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        forget(player);
        TOLD_ULTRA.remove(player.getUUID());
    }

    public static void forget(ServerPlayer player) {
        clear(player);
        resetCooldowns(player);
    }

    public static void resetCooldowns(ServerPlayer player) {
        LAST_MENU.remove(player.getUUID());
        LAST_FIGHT.remove(player.getUUID());
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        COPIES_OUT_BY_TRAINEE.clear();
        LAST_MENU.clear();
        LAST_FIGHT.clear();
        TOLD_ULTRA.clear();
        RECENT_DEATHS.clear();
    }

    public static TrainingMenuS2C menu(ServerPlayer player) {
        List<TrainingMenuS2C.Section> sections = new ArrayList<>();
        String last = lastFought(player);
        Opponent lastOne = last.isEmpty() ? null : find(player, last);
        if (lastOne != null) sections.add(new TrainingMenuS2C.Section(TrainingMenuS2C.LAST, "", foes(List.of(lastOne))));
        for (TrainingMath.Group<Opponent> group : TrainingMath.group(sagaBosses(player), Opponent::saga, storyOrder())) {
            Saga saga = group.saga() == null ? null : QuestRegistry.getSaga(group.saga());
            sections.add(new TrainingMenuS2C.Section(saga == null ? TrainingMenuS2C.SIDE : TrainingMenuS2C.SAGA, sagaName(saga), foes(group.items())));
        }
        sections.add(new TrainingMenuS2C.Section(TrainingMenuS2C.MOBS, "", foes(beaten(player))));
        return new TrainingMenuS2C(opponents(player).size(), ZeroConfig.SERVER.trainingMaxOpponents.get(), sections);
    }

    private static String sagaName(Saga saga) {
        if (saga == null) return "";
        return saga.getName() == null || saga.getName().isBlank() ? saga.getId() : saga.getName();
    }

    private static List<TrainingMenuS2C.Foe> foes(List<Opponent> list) {
        List<TrainingMenuS2C.Foe> out = new ArrayList<>(list.size());
        for (Opponent o : list) {
            out.add(new TrainingMenuS2C.Foe(o.id().text(), o.type().getDescriptionId(), o.count(), o.quest(), Math.round(o.health()), o.times()));
        }
        return out;
    }

    public static Result open(ServerPlayer player) {
        if (cooling(LAST_MENU, player, MENU_COOLDOWN)) return new Result("cooldown", 0, Component.empty());
        Result no = blocked(player);
        if (no != null) return no;
        if (ZeroNetwork.reachable(player)) ZeroNetwork.send(player, menu(player));
        else lines(player, "").forEach(player::sendSystemMessage);
        return new Result("ok", 0, Component.empty());
    }

    public static List<Component> lines(ServerPlayer player, String search) {
        TrainingMenuS2C menu = menu(player);
        List<Component> out = new ArrayList<>();
        out.add(TrainingText.out(menu.out(), menu.max()).copy().withStyle(ChatFormatting.AQUA));
        Function<String, Component> readable = Component::translatable;
        var shown = TrainingMath.filter(menu.sections(), TrainingMenuS2C.Section::foes,
                s -> TrainingText.header(s, s.foes().size(), readable).getString(), f -> TrainingText.line(f, readable).getString(), search);
        for (var section : shown) {
            out.add(TrainingText.header(section.section(), section.foes().size(), readable).copy().withStyle(ChatFormatting.GOLD));
            for (TrainingMenuS2C.Foe f : section.foes()) {
                out.add(Component.literal(" ").append(fightLink(f, menu.max())).append(" ").append(TrainingText.line(f, readable)));
            }
        }
        if (shown.isEmpty()) {
            out.add(Component.translatableWithFallback("gui.dmzzero.list.no_match", "Nothing matches \"%s\".", search.trim())
                    .withStyle(ChatFormatting.GRAY));
        }
        return out;
    }

    private static MutableComponent fightLink(TrainingMenuS2C.Foe f, int max) {
        return Component.translatableWithFallback("message.dmzzero.training.fight_link", "[Fight]").withStyle(s -> s
                .withColor(ChatFormatting.GREEN)
                .withClickEvent(new ClickEvent(ClickEvent.Action.SUGGEST_COMMAND, "/dmzzero training fight " + f.count() + " " + f.id()))
                .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.translatableWithFallback(
                        "message.dmzzero.training.fight_hover", "Set how many to fight, then press Enter. Up to %s at once.", max))));
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        register(event.getDispatcher());
    }

    static void register(CommandDispatcher<CommandSourceStack> d) {
        d.register(ZeroCommand.root().then(ZeroCommand.TRAINING.node()
                .executes(Training::openFromCommand)
                .then(Commands.literal("fight").then(Commands.argument("count", IntegerArgumentType.integer(1))
                        .then(Commands.argument("id", StringArgumentType.greedyString()).executes(Training::fightFromCommand))))
                .then(Commands.literal("clear").executes(Training::clearFromCommand))
                .then(Commands.literal("list")
                        .executes(c -> list(c.getSource(), ""))
                        .then(Commands.argument("search", StringArgumentType.greedyString())
                                .executes(c -> list(c.getSource(), StringArgumentType.getString(c, "search")))))));
    }

    private static int openFromCommand(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ServerPlayer player = c.getSource().getPlayerOrException();
        Result r = open(player);
        if (tellsWhyNot(player, r)) c.getSource().sendFailure(r.line());
        return "ok".equals(r.reason()) ? 1 : 0;
    }

    private static int fightFromCommand(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ServerPlayer player = c.getSource().getPlayerOrException();
        Result r = fight(player, StringArgumentType.getString(c, "id"), IntegerArgumentType.getInteger(c, "count"));
        player.displayClientMessage(r.line(), true);
        return r.made();
    }

    private static int clearFromCommand(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ServerPlayer player = c.getSource().getPlayerOrException();
        int n = clear(player);
        player.displayClientMessage(Component.translatableWithFallback("message.dmzzero.training.cleared",
                "Sent %s training copies away.", n).withStyle(ChatFormatting.GRAY), true);
        refreshMenuLeftOpen(player);
        return n;
    }

    private static void refreshMenuLeftOpen(ServerPlayer player) {
        if (ZeroNetwork.reachable(player) && blocked(player) == null) ZeroNetwork.send(player, menu(player));
    }

    private static boolean tellsWhyNot(ServerPlayer player, Result r) {
        if ("ok".equals(r.reason()) || "cooldown".equals(r.reason())) return false;
        return !"ultra".equals(r.reason()) || TOLD_ULTRA.add(player.getUUID());
    }

    private static int list(CommandSourceStack source, String search) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        Result no = blocked(player);
        if (no != null) {
            source.sendFailure(no.line());
            return 0;
        }
        List<Component> lines = lines(player, search);
        lines.forEach(player::sendSystemMessage);
        return lines.size();
    }

    public static int spawned() {
        return spawned;
    }

    public static int knockouts() {
        return knockouts;
    }

    static int tracked() {
        return COPIES_OUT_BY_TRAINEE.size();
    }
}
