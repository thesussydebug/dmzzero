package com.dmzzero.flight;

import com.dragonminez.common.init.entities.BlackNimbusEntity;
import com.dragonminez.common.init.entities.FlyingNimbusEntity;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.Nullable;

public final class Nimbus {
    private static final int FLYING = 0xFFF852;
    private static final int BLACK = 0x272D67;

    private Nimbus() {
    }

    public static boolean is(@Nullable Entity entity) {
        return entity instanceof FlyingNimbusEntity || entity instanceof BlackNimbusEntity;
    }

    public static int color(Entity nimbus) {
        return nimbus instanceof BlackNimbusEntity ? BLACK : FLYING;
    }
}
