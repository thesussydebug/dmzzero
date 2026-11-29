package com.dmzzero.compat.jade;

import com.dmzzero.garden.SenzuBushBlock;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;

// Jade finds this by its annotation, so DMZ Zero never loads it, or any Jade class, when Jade isn't installed. nothing
// goes in register(): Jade asks a server for data only about block entities, and the bush has none (see SenzuBushInfo)
@WailaPlugin
public final class ZeroJadePlugin implements IWailaPlugin {

    @Override
    public void registerClient(IWailaClientRegistration registration) {
        registration.registerBlockComponent(new SenzuBushProvider(), SenzuBushBlock.class);
    }
}
