package com.dmzzero.client;

import com.dmzzero.DMZZero;
import com.dmzzero.ZeroConfig;
import com.dmzzero.settings.ConfigFiles;
import com.dmzzero.settings.LineFile;
import com.dmzzero.settings.ServerProfile;
import com.dmzzero.settings.SettingsEdits;
import com.dmzzero.settings.SettingsTree;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.config.ModConfigEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID, value = Dist.CLIENT)
public final class PerServer {
    private static final String FOLDER = "dmzzero/servers/";
    private static String current;

    private PerServer() {
    }

    public static void register() {
        FMLJavaModLoadingContext.get().getModEventBus().addListener(PerServer::onReload);
    }

    public static String current() {
        return current;
    }

    @SubscribeEvent
    public static void onLoggingIn(ClientPlayerNetworkEvent.LoggingIn event) {
        current = null;
        if (!ZeroConfig.CLIENT.perServer.get()) return;
        current = key(Minecraft.getInstance());
        List<String> lines = LineFile.read(file(current));
        if (lines.isEmpty()) return;
        int changed = apply(ServerProfile.parse(lines));
        if (changed > 0) DMZZero.LOG.info("Loaded {} DMZ Zero settings kept for {}", changed, current);
    }

    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        if (current != null && ZeroConfig.CLIENT.perServer.get()) save(current);
        current = null;
    }

    private static void onReload(ModConfigEvent.Reloading event) {
        if (event.getConfig().getSpec() != ZeroConfig.CLIENT_SPEC) return;
        Minecraft mc = Minecraft.getInstance();
        mc.execute(() -> {
            if (!ZeroConfig.CLIENT.perServer.get() || mc.player == null) {
                current = null;
                return;
            }
            if (current == null) current = key(mc);
            save(current);
        });
    }

    static String key(Minecraft mc) {
        ServerData server = mc.getCurrentServer();
        if (server == null || mc.isLocalServer()) return ServerProfile.SINGLEPLAYER;
        return ServerProfile.key(server.ip, server.isLan());
    }

    public static String file(String key) {
        return FOLDER + key + ".txt";
    }

    public static void save(String key) {
        Map<String, Object> values = new LinkedHashMap<>();
        for (SettingsTree.Item item : SettingsTree.of(ZeroConfig.CLIENT_SPEC)) values.put(item.path(), item.value().get());
        LineFile.write(file(key), ServerProfile.lines(values));
    }

    public static int apply(Map<String, String> saved) {
        SettingsEdits edits = SettingsEdits.of(ZeroConfig.CLIENT_SPEC, ConfigFiles.CLIENT);
        int changed = 0;
        for (SettingsTree.Item item : SettingsTree.of(ZeroConfig.CLIENT_SPEC)) {
            if (ServerProfile.EXCLUDED.contains(item.path())) continue;
            Object value = ServerProfile.value(saved.get(item.path()), item.type(), item.min(), item.max());
            ForgeConfigSpec.ValueSpec rule = ZeroConfig.CLIENT_SPEC.getSpec().get(item.path());
            if (value == null || !rule.test(value) || value.equals(item.value().get())) continue;
            edits.set(item, value);
            changed++;
        }
        if (changed > 0) edits.save();
        return changed;
    }
}
