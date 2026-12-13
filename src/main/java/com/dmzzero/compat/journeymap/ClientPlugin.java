package com.dmzzero.compat.journeymap;

import com.dmzzero.DMZZero;
import journeymap.api.v2.client.IClientAPI;
import journeymap.api.v2.client.IClientPlugin;
import journeymap.api.v2.common.JourneyMapPlugin;
import journeymap.api.v2.common.event.ClientEventRegistry;

@JourneyMapPlugin(apiVersion = "2.0.0")
public final class ClientPlugin implements IClientPlugin {

    @Override
    public String getModId() {
        return DMZZero.MOD_ID;
    }

    @Override
    public void initialize(IClientAPI api) {
        ClientEventRegistry.ENTITY_RADAR_UPDATE_EVENT.subscribe(DMZZero.MOD_ID, ClientRadar::update);
    }
}
