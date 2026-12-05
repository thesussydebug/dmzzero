package com.dmzzero.settings;

import com.dmzzero.DMZZero;
import com.dmzzero.ZeroConfig;
import com.dmzzero.moon.MoonWish;
import com.dmzzero.network.ServerSettingsS2C;
import com.dmzzero.network.ZeroNetwork;
import com.electronwill.nightconfig.core.file.CommentedFileConfig;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerAboutToStartEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ConfigTracker;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.config.ModConfigEvent;
import net.minecraftforge.server.ServerLifecycleHooks;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

// config/dmzzero/server.toml: carried over from a world's old file while it's untouched, and sent to every player who joins
@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID)
public final class ServerSettings {

    private ServerSettings() {
    }

    /** Runs in the mod constructor, before forge reads any config file. */
    public static void prepare(Path configDir) {
        try {
            if (ConfigFiles.moveOldClientFile(configDir)) DMZZero.LOG.info("Moved dmzzero-client.toml to config/{}", ConfigFiles.CLIENT);
        } catch (IOException e) {
            DMZZero.LOG.warn("Couldn't move dmzzero-client.toml to config/{}: {}", ConfigFiles.CLIENT, e.toString());
        }
        upgrade(configDir.resolve(ConfigFiles.SERVER), ConfigMigration.SERVER);
        upgrade(configDir.resolve(ConfigFiles.CLIENT), ConfigMigration.CLIENT);
    }

    private static void upgrade(Path file, List<ConfigMigration.Step> steps) {
        try {
            ConfigMigration.Result result = ConfigFiles.upgrade(file, steps);
            if (result == null || result.untouched()) return;
            if (result.newer()) {
                DMZZero.LOG.warn("{} is from a newer DMZ Zero (config version {}, this one reads {}). The settings this version doesn't know are dropped; the file as it was is saved as {}",
                        file, result.from(), result.to(), ConfigFiles.backup(file, result.from()));
                return;
            }
            DMZZero.LOG.info("Brought {} from config version {} to {}", file, result.from(), result.to());
            result.changes().forEach(change -> DMZZero.LOG.info("  {}", change));
            if (result.needsBackup()) DMZZero.LOG.info("The file as it was is saved as {}", ConfigFiles.backup(file, result.from()));
        } catch (IOException e) {
            DMZZero.LOG.warn("Couldn't bring {} up to date, so Forge reads it as it is: {}", file, e.toString());
        }
    }

    @SubscribeEvent
    public static void onAboutToStart(ServerAboutToStartEvent event) {
        Path old = event.getServer().getWorldPath(LevelResource.ROOT).resolve("serverconfig").resolve(ConfigFiles.OLD_SERVER);
        try {
            int copied = ConfigFiles.copyIfUntouched(old, ZeroConfig.SERVER_SPEC);
            if (copied < 0) return;
            ZeroConfig.SERVER_SPEC.save();
            DMZZero.LOG.info("Copied {} settings from {} to config/{}; the old file is no longer read", copied, old, ConfigFiles.SERVER);
        } catch (IOException e) {
            DMZZero.LOG.warn("Couldn't read the old settings in {}: {}", old, e.toString());
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) ZeroNetwork.send(player, ServerSettingsS2C.of(ZeroConfig.SERVER_SPEC));
    }

    /** Mod bus. Forge reloads the file when it changes on disk, on its own watcher thread. */
    public static void onReload(ModConfigEvent.Reloading event) {
        if (event.getConfig().getSpec() == ZeroConfig.SERVER_SPEC) sendToAll();
    }

    /** Sends everyone on this server its settings as they are now. Does nothing without a server. */
    public static void sendToAll() {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server != null) server.execute(() -> sendToAll(server));
    }

    public static void reload(CommandSourceStack source) {
        ModConfig config = ConfigTracker.INSTANCE.fileMap().get(ConfigFiles.SERVER);
        if (config == null || !(config.getConfigData() instanceof CommentedFileConfig live)) return;
        if (!Files.isRegularFile(live.getNioPath())) {
            source.sendFailure(Component.translatableWithFallback("message.dmzzero.settings.missing",
                    "DMZ Zero's server.toml is missing, so its settings stay as they were."));
            return;
        }
        Map<String, Object> before = values();
        try {
            readInto(live);
        } catch (IOException | RuntimeException e) {
            DMZZero.LOG.warn("Couldn't reload {}: {}", live.getNioPath(), e.toString());
            source.sendFailure(Component.translatableWithFallback("message.dmzzero.settings.unreadable",
                    "DMZ Zero's server.toml couldn't be read, so its settings stay as they were: %s", String.valueOf(e.getMessage())));
            return;
        }
        int changed = changed(before, values());
        sendToAll();
        source.sendSuccess(() -> Component.translatableWithFallback("message.dmzzero.settings.reloaded",
                "DMZ Zero's server settings reloaded: %s changed.", changed), true);
    }

    private static void readInto(CommentedFileConfig live) throws IOException {
        Path file = live.getNioPath().toRealPath();
        try (CommentedFileConfig read = CommentedFileConfig.builder(file).preserveInsertionOrder().build()) {
            read.load();
            if (!ZeroConfig.SERVER_SPEC.isCorrect(read)) {
                ZeroConfig.SERVER_SPEC.correct(read);
                SettingsEdits.replaceFile(read, file);
            }
            for (SettingsTree.Item item : SettingsTree.of(ZeroConfig.SERVER_SPEC)) {
                SettingsEdits.replace(live, item, read.get(item.value().getPath()));
            }
        }
    }

    static int changed(Map<String, ?> before, Map<String, ?> after) {
        int n = 0;
        for (Map.Entry<String, ?> e : after.entrySet()) if (!Objects.equals(before.get(e.getKey()), e.getValue())) n++;
        return n;
    }

    private static Map<String, Object> values() {
        Map<String, Object> out = new HashMap<>();
        for (SettingsTree.Item item : SettingsTree.of(ZeroConfig.SERVER_SPEC)) out.put(item.path(), item.value().get());
        return out;
    }

    private static void sendToAll(MinecraftServer server) {
        MoonWish.update();
        ServerSettingsS2C msg = ServerSettingsS2C.of(ZeroConfig.SERVER_SPEC);
        for (ServerPlayer player : server.getPlayerList().getPlayers()) ZeroNetwork.send(player, msg);
    }
}
