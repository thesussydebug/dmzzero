package com.dmzzero.animals;

import com.dmzzero.DMZZero;
import com.dmzzero.ZeroConfig;
import com.dmzzero.impact.Standoffs;
import com.dmzzero.scouter.Scouters;
import com.dmzzero.sense.CreaturePower;
import com.dmzzero.status.TickCost;
import com.dragonminez.common.quest.PartyManager;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID)
public final class AnimalFear {
    public static final TagKey<EntityType<?>> FEARLESS = TagKey.create(Registries.ENTITY_TYPE, new ResourceLocation(DMZZero.MOD_ID, "fearless"));
    private static final int COST = TickCost.id("world.animals", () -> AnimalFear.SCARED.size());
    private static final int LOOK_EVERY_TICKS = 10;
    private static final int MAX_SCARED_PER_AURA = 32;
    private static final int RUN_BLOCKS = 16;
    private static final int TRIES = 6;
    private static final int FRIGHT_TICKS = 60;
    private static final Map<UUID, Long> SCARED = new HashMap<>();
    private static int frightened;

    private AnimalFear() {
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        MinecraftServer server = event.getServer();
        long now = server.getTickCount();
        if (now % LOOK_EVERY_TICKS != 0) return;
        if (!ZeroConfig.SERVER.animalFear.get()) {
            SCARED.clear();
            return;
        }
        long start = TickCost.start();
        if (!SCARED.isEmpty()) SCARED.values().removeIf(until -> now >= until);
        for (ServerPlayer p : server.getPlayerList().getPlayers()) scare(p, now);
        TickCost.add(COST, start);
    }

    public static int scare(ServerPlayer player, long now) {
        if (!ZeroConfig.SERVER.animalFear.get() || !Standoffs.auraUp(player) || Scouters.cloaked(player)) return 0;
        double power = CreaturePower.of(player);
        double radius = ZeroConfig.SERVER.animalFearRadius.get(), ratio = ZeroConfig.SERVER.animalFearRatio.get();
        double speed = ZeroConfig.SERVER.animalFearSpeed.get();
        ServerLevel level = player.serverLevel();
        List<Animal> near = level.getEntitiesOfClass(Animal.class, player.getBoundingBox().inflate(radius, 6, radius),
                a -> candidate(a) && a.distanceToSqr(player) <= radius * radius);
        if (near.isEmpty()) return 0;
        near.sort(Comparator.comparingDouble(a -> a.distanceToSqr(player)));
        int scared = 0;
        for (Animal a : near) {
            if (scared >= MAX_SCARED_PER_AURA) break;
            if (!FearMath.fears(CreaturePower.of(a), power, ratio)) continue;
            boolean fresh = FearMath.fresh(SCARED.get(a.getUUID()), now);
            SCARED.put(a.getUUID(), now + FRIGHT_TICKS);
            scared++;
            if (friendly(a, player) || a instanceof TamableAnimal pet && pet.isOrderedToSit()) {
                if (fresh && a instanceof Wolf) a.playSound(SoundEvents.WOLF_WHINE, 1.0f, 1.0f);
                continue;
            }
            if (fresh) startle(a);
            if (fresh || a.getNavigation().isDone()) run(a, player, speed);
        }
        frightened += scared;
        return scared;
    }

    private static boolean candidate(Animal a) {
        return a.isAlive() && !a.isNoAi() && !a.isPassenger() && !a.isVehicle() && !a.isLeashed() && a.getTarget() == null && !(a instanceof Enemy)
                && !a.getType().is(FEARLESS);
    }

    static boolean friendly(Animal a, ServerPlayer player) {
        if (!(a instanceof OwnableEntity pet) || pet.getOwnerUUID() == null) return false;
        if (pet.getOwnerUUID().equals(player.getUUID())) return true;
        return pet.getOwner() instanceof Player owner && PartyManager.areInSameParty(player, owner);
    }

    private static void startle(Animal a) {
        if (a instanceof AbstractHorse horse) horse.makeMad();
        else if (a instanceof Wolf) a.playSound(SoundEvents.WOLF_WHINE, 1.0f, 1.2f);
    }

    private static void run(Animal a, ServerPlayer player, double speed) {
        Vec3 to = DefaultRandomPos.getPosAway(a, RUN_BLOCKS, 7, player.position());
        if (to == null) to = farthest(a, player.position());
        if (to == null) {
            double[] xz = FearMath.away(player.getX(), player.getZ(), a.getX(), a.getZ(), RUN_BLOCKS);
            to = new Vec3(xz[0], a.getY(), xz[1]);
        }
        a.getNavigation().moveTo(to.x, to.y, to.z, speed);
    }

    private static Vec3 farthest(Animal a, Vec3 from) {
        Vec3 best = null;
        double most = a.position().distanceToSqr(from);
        for (int i = 0; i < TRIES; i++) {
            Vec3 p = DefaultRandomPos.getPos(a, RUN_BLOCKS / 2, 7);
            if (p != null && p.distanceToSqr(from) > most) {
                most = p.distanceToSqr(from);
                best = p;
            }
        }
        return best;
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        SCARED.clear();
    }

    public static void forget() {
        SCARED.clear();
    }

    public static int frightened() {
        return frightened;
    }
}
