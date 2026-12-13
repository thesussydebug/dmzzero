package com.dmzzero.compat.journeymap;

import com.dmzzero.DMZZero;
import com.dmzzero.ZeroConfig;
import com.dmzzero.compat.Links;
import journeymap.api.v2.common.JourneyMapPlugin;
import journeymap.api.v2.common.event.ServerEventRegistry;
import journeymap.api.v2.server.IServerAPI;
import journeymap.api.v2.server.IServerPlugin;
import journeymap.api.v2.server.event.PlayerRadarUpdateEvent;
import net.minecraft.server.level.ServerPlayer;

@JourneyMapPlugin(apiVersion = "2.0.0")
public final class ServerPlugin implements IServerPlugin {

    @Override
    public String getModId() {
        return DMZZero.MOD_ID;
    }

    @Override
    public void initialize(IServerAPI api) {
        ServerEventRegistry.PLAYER_RADAR_UPDATE_EVENT.unsubscribe(this, DMZZero.MOD_ID);
        ServerEventRegistry.PLAYER_RADAR_UPDATE_EVENT.subscribe(this, DMZZero.MOD_ID, ServerPlugin::update);
        Links.mapPluginStarted();
    }

    private static void update(PlayerRadarUpdateEvent event) {
        ServerPlayer remote = event.getRemote();
        if (remote != null && ZeroConfig.SERVER.cloakMaps.get() && Radar.hides(remote, event.getReceiver(), ZeroConfig.SERVER.cloakMapsOps.get())) {
            event.setVisible(false);
        }
    }
}
