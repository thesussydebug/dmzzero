package com.dmzzero;

import com.dmzzero.compat.DmzPlus;
import com.dmzzero.bottle.DispenserFill;
import com.dmzzero.garden.Compost;
import com.dmzzero.network.KiBlastChannel;
import com.dmzzero.network.TwinChannel;
import com.dmzzero.network.ZeroNetwork;
import com.dmzzero.settings.ConfigFiles;
import com.dmzzero.settings.ServerSettings;
import com.dmzzero.settings.SettingCondition;
import com.dmzzero.status.GeckoCheck;
import com.mojang.logging.LogUtils;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.event.lifecycle.FMLLoadCompleteEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLPaths;
import org.slf4j.Logger;

@Mod(DMZZero.MOD_ID)
public final class DMZZero {
    public static final String MOD_ID = "dmzzero";
    public static final Logger LOG = LogUtils.getLogger();

    public DMZZero() {
        FMLJavaModLoadingContext.get().getModEventBus().addListener(this::setup);
        FMLJavaModLoadingContext.get().getModEventBus().addListener(this::loaded);
        ZeroRegistry.register(FMLJavaModLoadingContext.get().getModEventBus());
        ServerSettings.prepare(FMLPaths.CONFIGDIR.get());
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, ZeroConfig.SERVER_SPEC, ConfigFiles.SERVER);
        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, ZeroConfig.CLIENT_SPEC, ConfigFiles.CLIENT);
        FMLJavaModLoadingContext.get().getModEventBus().addListener(ServerSettings::onReload);
        if (FMLEnvironment.dist == Dist.CLIENT && ModList.get().isLoaded("appleskin")) com.dmzzero.client.AppleSkinCompat.register();
        DmzPlus.listen();
        GeckoCheck.register();
        if (FMLEnvironment.dist == Dist.CLIENT) com.dmzzero.client.SettingsScreen.register();
        if (FMLEnvironment.dist == Dist.CLIENT) com.dmzzero.client.PerServer.register();
    }

    private void loaded(FMLLoadCompleteEvent event) {
        event.enqueueWork(DispenserFill::register);
    }

    private void setup(FMLCommonSetupEvent event) {
        event.enqueueWork(ZeroNetwork::register);
        event.enqueueWork(KiBlastChannel::register);
        event.enqueueWork(TwinChannel::register);
        event.enqueueWork(Compost::register);
        event.enqueueWork(SettingCondition::register);
        event.enqueueWork(com.dmzzero.compat.Waystones::listen);
        event.enqueueWork(() -> {
            if (com.dmzzero.magic.GlindMagic.install()) LOG.info("DMZ Zero: Glinds can cast spells");
        });
        ModList mods = ModList.get();
        LOG.info("DMZ Zero {} with DragonMineZ {}, Overhaul {}, Sparking {}, Ultra {}, Plus {}",
                version(mods, MOD_ID), version(mods, "dragonminez"), version(mods, "dmzrevamp"), version(mods, "dmzsparking"),
                version(mods, "dmzultra"), version(mods, "dmzplus"));
    }

    public static String version(ModList mods, String id) {
        return mods.getModContainerById(id)
                .map(c -> c.getModInfo().getVersion().toString())
                .orElse("not installed");
    }
}
