package com.dmzzero.compat;

import com.dmzzero.moon.Moon;
import com.dmzzero.moon.MoonSpot;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;

import java.lang.reflect.Method;
import java.util.Optional;

final class PlusMoon {
    private static final ResourceLocation MOON = new ResourceLocation("dmzplus", "moon");
    private static final String API = "dev.dmzplus.api.";
    private static final Method IS_ON = method("PlusParts", "isOn", type("PlusParts$Part"));
    private static final Object SPACE = constant("PlusParts$Part", "SPACE");
    private static final Method IS_DESTROYED = method("PlusPlanets", "isDestroyed", MinecraftServer.class, ResourceLocation.class);
    private static final Method DESTROY = method("PlusPlanets", "destroy", MinecraftServer.class, ResourceLocation.class);
    private static final Method RESTORE = method("PlusPlanets", "restore", MinecraftServer.class, ResourceLocation.class);
    private static final Method IN_SKY = method("PlusPlanets", "inSky", ServerLevel.class, Vec3.class, ResourceLocation.class);
    private static final Method DIRECTION = method("PlanetInSky", "direction");
    private static final Method RADIUS = method("PlanetInSky", "angularRadius");

    private PlusMoon() {
    }

    static void listen() {
        listen("PlanetDestroyedEvent", true);
        listen("PlanetRestoredEvent", false);
    }

    static boolean spaceOn() {
        return (Boolean) call(IS_ON, null, SPACE);
    }

    static boolean destroyed(MinecraftServer server) {
        return (Boolean) call(IS_DESTROYED, null, server, MOON);
    }

    static boolean destroy(MinecraftServer server) {
        return (Boolean) call(DESTROY, null, server, MOON);
    }

    static void restore(MinecraftServer server) {
        call(RESTORE, null, server, MOON);
    }

    static MoonSpot spot(ServerLevel level, Vec3 eye) {
        return ((Optional<?>) call(IN_SKY, null, level, eye, MOON)).map(PlusMoon::spot).orElse(null);
    }

    private static MoonSpot spot(Object sky) {
        Vec3 dir = (Vec3) call(DIRECTION, sky);
        return MoonSpot.at(dir.x, dir.y, dir.z, (Double) call(RADIUS, sky));
    }

    private static void listen(String name, boolean gone) {
        Class<? extends Event> event = type(name).asSubclass(Event.class);
        Method server = method(name, "getServer");
        Method planet = method(name, "getPlanet");
        MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, event, e -> {
            if (MOON.equals(call(planet, e))) Moon.plusChanged((MinecraftServer) call(server, e), gone);
        });
    }

    private static Class<?> type(String name) {
        try {
            return Class.forName(API + name, false, PlusMoon.class.getClassLoader());
        } catch (ClassNotFoundException e) {
            throw new NoClassDefFoundError(API + name);
        }
    }

    private static Method method(String owner, String name, Class<?>... params) {
        try {
            return type(owner).getMethod(name, params);
        } catch (NoSuchMethodException e) {
            throw new NoSuchMethodError(API + owner + "." + name);
        }
    }

    private static Object constant(String owner, String name) {
        try {
            return type(owner).getField(name).get(null);
        } catch (ReflectiveOperationException e) {
            throw new NoSuchFieldError(API + owner + "." + name);
        }
    }

    private static Object call(Method method, Object target, Object... args) {
        try {
            return method.invoke(target, args);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("DragonMine Z Plus's " + method.getName() + " failed", e);
        }
    }
}
