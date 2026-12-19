package com.dmzzero.status;

import com.dmzzero.DMZZero;
import com.dmzzero.ZeroConfig;
import com.dmzzero.chamber.Training;
import com.dmzzero.compat.DmzPlus;
import com.dmzzero.compat.DmzUltra;
import com.dmzzero.compat.Links;
import com.dmzzero.heal.HealSave;
import com.dmzzero.heal.WorldHealing;
import com.dmzzero.network.ZeroNetwork;
import com.dmzzero.potential.PotentialChoice;
import com.dmzzero.settings.SettingsTree;
import com.google.common.collect.Iterables;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import net.minecraft.SharedConstants;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameRules;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.loading.FMLLoader;
import net.minecraftforge.forgespi.language.IModInfo;

import java.lang.management.ManagementFactory;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.List;

public final class DebugReport {
    static final int FORMAT = 4;
    private static final long MB = 1024 * 1024;

    private DebugReport() {
    }

    public static JsonObject of(MinecraftServer server) {
        JsonObject out = new JsonObject();
        out.addProperty("format", FORMAT);
        out.addProperty("time", Instant.now().truncatedTo(ChronoUnit.SECONDS).toString());
        out.add("dmzzero", zero());
        out.add("environment", environment(server));
        out.add("mods", mods());
        out.add("links", links());
        out.add("conflicts", conflicts(server));
        out.add("hooks", hooks());
        out.add("server", server(server));
        out.add("dimensions", dimensions(server));
        out.add("ticks", ticks(server));
        out.add("settings", settings());
        out.add("gamerules", gamerules(server.getGameRules()));
        out.add("forms", FormReport.forms());
        out.add("stackForms", FormReport.stackForms());
        return out;
    }

    private static JsonObject zero() {
        JsonObject out = new JsonObject();
        IModInfo mod = ModList.get().getModContainerById(DMZZero.MOD_ID).orElseThrow().getModInfo();
        out.addProperty("version", mod.getVersion().toString());
        out.addProperty("file", mod.getOwningFile().getFile().getFileName());
        out.addProperty("protocol", ZeroNetwork.protocol());
        return out;
    }

    private static JsonObject environment(MinecraftServer server) {
        Runtime runtime = Runtime.getRuntime();
        JsonObject out = new JsonObject();
        out.addProperty("minecraft", SharedConstants.getCurrentVersion().getName());
        out.addProperty("forge", FMLLoader.versionInfo().forgeVersion());
        out.addProperty("side", server.isDedicatedServer() ? "dedicated" : "integrated");
        out.addProperty("java", System.getProperty("java.version"));
        out.addProperty("javaVendor", System.getProperty("java.vendor"));
        out.addProperty("os", System.getProperty("os.name") + " " + System.getProperty("os.version"));
        out.addProperty("arch", System.getProperty("os.arch"));
        out.addProperty("cpus", runtime.availableProcessors());
        out.addProperty("heapUsedMb", (runtime.totalMemory() - runtime.freeMemory()) / MB);
        out.addProperty("heapMaxMb", runtime.maxMemory() / MB);
        out.addProperty("uptimeSeconds", ManagementFactory.getRuntimeMXBean().getUptime() / 1000);
        return out;
    }

    private static JsonObject mods() {
        JsonObject out = new JsonObject();
        ModList.get().getMods().stream().sorted(Comparator.comparing(IModInfo::getModId))
                .forEach(mod -> out.addProperty(mod.getModId(), mod.getVersion().toString()));
        return out;
    }

    private static JsonObject hooks() {
        JsonObject out = new JsonObject();
        out.addProperty("found", HookPlugin.bound());
        out.addProperty("total", HookPlugin.hooks());
        out.addProperty("mixinsApplied", HookPlugin.applied());
        out.addProperty("mixinsRequired", HookPlugin.required());
        out.addProperty("mixinsOptional", HookPlugin.optional());
        out.add("missed", array(HookPlugin.missed()));
        return out;
    }

    private static JsonObject server(MinecraftServer server) {
        List<ServerPlayer> players = server.getPlayerList().getPlayers();
        JsonObject out = new JsonObject();
        out.addProperty("players", players.size());
        out.addProperty("playersWithDmzZero", players.stream().filter(ZeroNetwork::reachable).count());
        out.addProperty("tickMs", round(server.getAverageTickTime()));
        out.addProperty("ticks", server.getTickCount());
        out.addProperty("viewDistance", server.getPlayerList().getViewDistance());
        out.addProperty("simulationDistance", server.getPlayerList().getSimulationDistance());
        out.addProperty("difficulty", server.getWorldData().getDifficulty().getKey());
        out.addProperty("hardcore", server.isHardcore());
        out.addProperty("onlineMode", server.usesAuthentication());
        return out;
    }

    private static JsonObject links() {
        JsonObject out = new JsonObject();
        Links.states().forEach(out::addProperty);
        return out;
    }

    private static JsonObject conflicts(MinecraftServer server) {
        boolean dedicated = server.isDedicatedServer();
        ModConflicts.Facts facts = facts();
        JsonObject mods = new JsonObject();
        for (ModConflicts.Mod mod : ModConflicts.checked(dedicated)) {
            if (!ModList.get().isLoaded(mod.id())) continue;
            JsonObject lines = new JsonObject();
            mod.conflicts().apply(facts).forEach(c -> lines.addProperty(c.key(), c.english()));
            mods.add(mod.id(), lines);
        }
        JsonObject out = new JsonObject();
        out.add("mods", mods);
        out.add("notChecked", array(dedicated ? ModConflicts.clientIds() : List.of()));
        return out;
    }

    private static ModConflicts.Facts facts() {
        return new ModConflicts.Facts(DmzUltra.hasPotential(), PotentialChoice.usesUltras(), ZeroConfig.SERVER.moonDestroyable.get(),
                ZeroConfig.SERVER.moonWithPlus.get(), DmzPlus.drawsMoon(), DmzPlus.sharesMoon(),
                PotentialChoice.ultraStillOn(), ZeroConfig.SERVER.senzuKeptInBackpacks.get(), Training.on(), DmzUltra.hasBeamClashes());
    }

    private static JsonObject dimensions(MinecraftServer server) {
        JsonObject out = new JsonObject();
        for (ServerLevel level : server.getAllLevels()) {
            JsonObject d = new JsonObject();
            d.addProperty("players", level.players().size());
            d.addProperty("chunks", level.getChunkSource().getLoadedChunksCount());
            d.addProperty("entities", Iterables.size(level.getAllEntities()));
            d.addProperty("healingBlocks", HealSave.get(level).queue().size());
            d.addProperty("healingRefused", WorldHealing.refused(level));
            d.addProperty("healingLetGo", WorldHealing.letGo(level));
            d.addProperty("healingGivenUp", WorldHealing.givenUp(level));
            out.add(level.dimension().location().toString(), d);
        }
        return out;
    }

    private static JsonObject ticks(MinecraftServer server) {
        TickWindow.Report report = TickCost.report();
        JsonObject out = new JsonObject();
        out.addProperty("timing", TickCost.timing());
        out.addProperty("windowTicks", report.ticks());
        out.addProperty("dmzZeroMs", round(report.totalMs()));
        out.addProperty("serverMs", round(report.wholeMs()));
        JsonObject ms = new JsonObject();
        for (TickWindow.Part part : report.parts()) ms.addProperty(part.name(), round(part.ms()));
        out.add("ms", ms);
        JsonObject held = new JsonObject();
        TickCost.held().forEach((name, count) -> {
            if (count > 0) held.addProperty(name, count);
        });
        out.add("inMemory", held);
        return out;
    }

    private static JsonObject settings() {
        JsonObject out = new JsonObject();
        add(out, "server", ZeroConfig.SERVER_SPEC);
        add(out, "client", ZeroConfig.CLIENT_SPEC);
        return out;
    }

    private static void add(JsonObject out, String file, ForgeConfigSpec spec) {
        if (spec.isLoaded()) out.add(file, settings(SettingsSummary.of(SettingsTree.of(spec))));
    }

    static JsonObject settings(SettingsSummary summary) {
        JsonObject out = new JsonObject();
        out.addProperty("switches", summary.switches());
        out.add("off", array(summary.off()));
        JsonObject changed = new JsonObject();
        for (SettingsSummary.Changed c : summary.changed()) {
            JsonObject values = new JsonObject();
            values.addProperty("value", c.value());
            values.addProperty("default", c.fallback());
            changed.add(c.path(), values);
        }
        out.add("changed", changed);
        return out;
    }

    private static JsonObject gamerules(GameRules rules) {
        JsonObject out = new JsonObject();
        GameRules.visitGameRuleTypes(new GameRules.GameRuleTypeVisitor() {
            @Override
            public <T extends GameRules.Value<T>> void visit(GameRules.Key<T> key, GameRules.Type<T> type) {
                out.addProperty(key.getId(), rules.getRule(key).toString());
            }
        });
        return out;
    }

    private static JsonArray array(List<String> values) {
        JsonArray out = new JsonArray();
        values.forEach(out::add);
        return out;
    }

    static double round(double ms) {
        return Double.isFinite(ms) ? Math.round(ms * 1000) / 1000.0 : 0;
    }
}
