package com.dmzzero.compat.jade;

import com.dmzzero.garden.SenzuBushBlock;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;

@WailaPlugin
public final class ZeroJadePlugin implements IWailaPlugin {

    @Override
    public void registerClient(IWailaClientRegistration registration) {
        registration.registerBlockComponent(new SenzuBushProvider(), SenzuBushBlock.class);
    }
}
