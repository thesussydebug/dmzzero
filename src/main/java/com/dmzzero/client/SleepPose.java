package com.dmzzero.client;

import com.dmzzero.ZeroConfig;
import net.minecraft.client.player.AbstractClientPlayer;
import software.bernie.geckolib.core.animatable.model.CoreGeoBone;
import software.bernie.geckolib.model.GeoModel;

public final class SleepPose {
    private SleepPose() {
    }

    public static boolean liesFlat(Object animated) {
        return animated instanceof AbstractClientPlayer player && player.isSleeping() && ZeroConfig.CLIENT.sleepFlat.get();
    }

    public static void straightenHead(GeoModel<?> model) {
        CoreGeoBone head = model.getAnimationProcessor().getBone("head");
        if (head == null) return;
        head.setRotX(0);
        head.setRotY(0);
        head.setRotZ(0);
    }
}
