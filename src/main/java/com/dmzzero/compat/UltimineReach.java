package com.dmzzero.compat;

import com.dmzzero.DMZZero;
import com.dmzzero.ZeroConfig;
import com.dmzzero.status.TickCost;
import com.dragonminez.common.stats.StatsCapability;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.stats.StatsProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.UUID;

@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID)
public final class UltimineReach {
    static final String MOD_ID = "ftbultimine";
    private static final boolean INSTALLED = ModList.get().isLoaded(MOD_ID);
    private static final ResourceLocation MAX_BLOCKS = new ResourceLocation(MOD_ID, "max_blocks_modifier");
    private static final UUID MODIFIER = UUID.fromString("0d4e2e70-6b1a-4c2e-9d55-7a3f00000456");
    private static final int CHECK_TICKS = 100;
    private static final int COST = TickCost.id("world.ultimine");
    private static Boolean testOn;

    private UltimineReach() {
    }

    public static String state() {
        if (!INSTALLED) return "absent";
        if (attribute() == null) return "attributeMissing";
        return on() ? "on" : "off";
    }

    public static void setTestOn(Boolean on) {
        testOn = on;
    }

    private static boolean on() {
        return testOn != null ? testOn : ZeroConfig.SERVER.ultimineStrength.get();
    }

    private static Attribute attribute() {
        return INSTALLED ? ForgeRegistries.ATTRIBUTES.getValue(MAX_BLOCKS) : null;
    }

    public static int apply(ServerPlayer player) {
        Attribute attribute = attribute();
        AttributeInstance instance = attribute == null ? null : player.getAttribute(attribute);
        if (instance == null) return 0;
        int extra = on() ? UltimineMath.extra(strength(player), ZeroConfig.SERVER.ultimineStrengthPerBlock.get(), ZeroConfig.SERVER.ultimineMaxExtra.get()) : 0;
        AttributeModifier current = instance.getModifier(MODIFIER);
        if (current != null && current.getAmount() == extra) return extra;
        if (current != null) instance.removeModifier(MODIFIER);
        if (extra > 0) instance.addTransientModifier(new AttributeModifier(MODIFIER, "DMZ Zero strength", extra, AttributeModifier.Operation.ADDITION));
        return extra;
    }

    private static double strength(ServerPlayer player) {
        StatsData data = StatsProvider.get(StatsCapability.INSTANCE, player).orElse(null);
        return data != null && data.getStatus().isHasCreatedCharacter() ? data.getStats().getStrength() : 0;
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !INSTALLED || event.getServer().getTickCount() % CHECK_TICKS != 0) return;
        long start = TickCost.start();
        MinecraftServer server = event.getServer();
        for (ServerPlayer player : server.getPlayerList().getPlayers()) apply(player);
        TickCost.add(COST, start);
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (INSTALLED && event.getEntity() instanceof ServerPlayer player) apply(player);
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (INSTALLED && event.getEntity() instanceof ServerPlayer player) apply(player);
    }
}
