package com.dmzzero.sound;

import com.dmzzero.DMZZero;
import com.dmzzero.ZeroConfig;
import com.dmzzero.status.TickCost;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID)
public final class FarSound {
    private static final int MAX_PENDING = 512;
    private static final List<Pending> PENDING = new ArrayList<>();
    private static final int COST = TickCost.id("world.sound", PENDING::size);
    private static int delayed;

    private FarSound() {
    }

    private record Boom(Holder<SoundEvent> sound, SoundSource source, Vec3 at, float pitch, long seed, double range) {
    }

    private record Pending(UUID player, ResourceKey<Level> level, long due, Boom boom, double distance) {
    }

    public static boolean on() {
        return ZeroConfig.SERVER.soundFar.get();
    }

    public static void play(ServerLevel level, Vec3 at, SoundEvent sound, SoundSource source, float pitch, double range) {
        Boom boom = new Boom(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(sound), source, at, pitch, level.random.nextLong(), range);
        long now = level.getServer().getTickCount();
        boolean travels = ZeroConfig.SERVER.soundDelay.get();
        int speed = ZeroConfig.SERVER.soundSpeed.get();
        for (ServerPlayer player : level.players()) {
            double distance = player.position().distanceTo(at);
            if (distance > range || player.connection == null) continue;
            int ticks = travels ? SoundTravel.ticks(distance, speed) : 0;
            if (ticks == 0 || PENDING.size() >= MAX_PENDING) {
                player.connection.send(packet(player, boom, distance));
            } else {
                PENDING.add(new Pending(player.getUUID(), level.dimension(), now + ticks, boom, distance));
                delayed++;
            }
        }
    }

    private static ClientboundSoundPacket packet(ServerPlayer player, Boom boom, double distance) {
        if (SoundTravel.heardAtSource(distance, boom.range())) {
            Vec3 at = boom.at();
            return new ClientboundSoundPacket(boom.sound(), boom.source(), at.x, at.y, at.z, SoundTravel.SOURCE_VOLUME, boom.pitch(), boom.seed());
        }
        Vec3 ear = player.getEyePosition();
        Vec3 heard = ear.add(boom.at().subtract(ear).normalize().scale(SoundTravel.FAR_COPY_DISTANCE));
        float volume = SoundTravel.gain(distance, boom.range());
        return new ClientboundSoundPacket(boom.sound(), boom.source(), heard.x, heard.y, heard.z, volume, boom.pitch(), boom.seed());
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || PENDING.isEmpty()) return;
        long start = TickCost.start();
        MinecraftServer server = event.getServer();
        long now = server.getTickCount();
        PENDING.removeIf(p -> {
            if (p.due() > now) return false;
            ServerPlayer player = server.getPlayerList().getPlayer(p.player());
            if (player != null && player.connection != null && player.level().dimension().equals(p.level())) {
                player.connection.send(packet(player, p.boom(), p.distance()));
            }
            return true;
        });
        TickCost.add(COST, start);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        UUID id = event.getEntity().getUUID();
        PENDING.removeIf(p -> p.player().equals(id));
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        PENDING.clear();
    }

    public static int delayed() {
        return delayed;
    }

    public static int pending() {
        return PENDING.size();
    }
}
