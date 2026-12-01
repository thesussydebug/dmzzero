package com.dmzzero.status;

import com.dmzzero.DMZZero;
import com.google.gson.JsonObject;
import net.minecraft.Util;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLPaths;

import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalDateTime;

@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID)
public final class ReportCommand {
    private static final int OPS = 2;

    private ReportCommand() {
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("dmzzero")
                .then(Commands.literal("debug")
                        .requires(src -> src.hasPermission(OPS))
                        .then(Commands.literal("report").executes(ctx -> report(ctx.getSource())))));
    }

    private static int report(CommandSourceStack src) {
        MinecraftServer server = src.getServer();
        JsonObject report = DebugReport.of(server);
        boolean full = !server.isDedicatedServer() || !src.isPlayer();
        Util.ioPool().execute(() -> save(src, report, full));
        return 1;
    }

    private static void save(CommandSourceStack src, JsonObject report, boolean full) {
        Path gameFolder = FMLPaths.GAMEDIR.get();
        try {
            Path file = ReportFile.write(gameFolder, LocalDateTime.now(), report);
            Component saved = Component.translatableWithFallback("command.dmzzero.debug.saved", "DMZ Zero debug report saved at: %s",
                    ReportFile.shown(gameFolder, file, full));
            src.getServer().execute(() -> src.sendSuccess(() -> saved, false));
        } catch (IOException e) {
            DMZZero.LOG.error("The debug report couldn't be saved", e);
            Component failed = Component.translatableWithFallback("command.dmzzero.debug.failed", "DMZ Zero couldn't save the debug report: %s",
                    e.getClass().getSimpleName());
            src.getServer().execute(() -> src.sendFailure(failed));
        }
    }
}
