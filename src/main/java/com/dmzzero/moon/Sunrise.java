package com.dmzzero.moon;

import com.dmzzero.DMZZero;
import com.dmzzero.ZeroConfig;
import com.dragonminez.common.events.DMZEvent;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID)
public final class Sunrise {
    private static final String ROOT = "dmzzero";
    private static final String MOONLIT = "moonlitOozaru";
    private static final Set<UUID> APES = new HashSet<>();
    private static int reverted;

    private Sunrise() {
    }

    @SubscribeEvent
    public static void onFormChange(DMZEvent.FormChangeEvent event) {
        ServerPlayer p = event.getPlayer();
        if (!MoonMath.oozaru(event.getNewForm())) {
            mark(p, false);
            return;
        }
        if (MoonMath.oozaru(event.getOldForm())) return;
        mark(p, MoonLook.byMoon(p));
    }

    static void tick(ServerLevel level) {
        if (APES.isEmpty() || !level.isDay()) return;
        for (ServerPlayer p : List.copyOf(level.players())) {
            if (APES.contains(p.getUUID())) atDawn(p);
        }
    }

    public static boolean atDawn(ServerPlayer p) {
        if (!moonlit(p) || !ZeroConfig.SERVER.moonDayReverts.get() || !p.serverLevel().isDay()) return false;
        if (!Moon.oozaru(p)) {
            mark(p, false);
            return false;
        }
        if (!Moon.shrinkBack(p, Component.translatableWithFallback("dmzzero.moon.sunrise",
                "The sun is up, and you shrink back to normal."))) {
            return false;
        }
        mark(p, false);
        reverted++;
        return true;
    }

    public static boolean moonlit(ServerPlayer p) {
        return APES.contains(p.getUUID());
    }

    public static int reverted() {
        return reverted;
    }

    static void mark(ServerPlayer p, boolean on) {
        if (on ? !APES.add(p.getUUID()) : !APES.remove(p.getUUID())) return;
        CompoundTag persisted = p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        CompoundTag root = persisted.getCompound(ROOT);
        if (on) root.putBoolean(MOONLIT, true);
        else root.remove(MOONLIT);
        persisted.put(ROOT, root);
        p.getPersistentData().put(Player.PERSISTED_NBT_TAG, persisted);
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p)) return;
        if (p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getCompound(ROOT).getBoolean(MOONLIT)) APES.add(p.getUUID());
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        APES.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onStopped(ServerStoppedEvent event) {
        APES.clear();
    }
}
