package com.dmzzero.status;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

public final class ModConflicts {
    public record Facts(boolean ultraFrom070, boolean ultraPotential, boolean moonOn, boolean moonWithPlus) {
    }

    public record Conflict(String key, String english) {
    }

    public record Mod(String id, String name, boolean clientOnly, Function<Facts, List<Conflict>> conflicts) {
    }

    public static final List<Mod> MODS = List.of(
            new Mod("dmzrevamp", "Overhaul", false, f -> List.of(
                    new Conflict("overhaulClash", "Combined beams in a clash: Overhaul"),
                    new Conflict("overhaulSets", "Advanced and Ultimate ki attacks in technique sets: Overhaul"))),
            new Mod("dmzultra", "DMZ Ultra", false, ModConflicts::ultra),
            new Mod("dmzplus", "DragonMine Z Plus", false, f -> List.of(f.moonOn() && f.moonWithPlus()
                    ? new Conflict("moonBoth", "Moon: both, DMZ Zero destroys it and Plus still draws it")
                    : new Conflict("moonPlus", "Moon: DragonMine Z Plus"))),
            new Mod("sophisticatedbackpacks", "Sophisticated Backpacks", false, f -> List.of(
                    new Conflict("backpacks", "Senzu beans in the Feeding Upgrade: DMZ Zero"))),
            new Mod("distanthorizons", "Distant Horizons", true, f -> List.of(
                    new Conflict("distantHorizons", "Clouds: Distant Horizons"))));

    private ModConflicts() {
    }

    public static List<Mod> checked(boolean dedicatedServer) {
        return MODS.stream().filter(m -> !(dedicatedServer && m.clientOnly())).toList();
    }

    public static List<String> clientNames() {
        return MODS.stream().filter(Mod::clientOnly).map(Mod::name).toList();
    }

    private static List<Conflict> ultra(Facts f) {
        List<Conflict> out = new ArrayList<>();
        if (f.ultraFrom070()) {
            out.add(new Conflict("ultraTraining", "Time Chamber training: DMZ Ultra"));
            out.add(f.ultraPotential() ? new Conflict("ultraPotential", "Potential: DMZ Ultra") : new Conflict("zeroPotential", "Potential: DMZ Zero"));
        }
        out.add(new Conflict("ultraVehicles", "Vehicle speed: both, DMZ Zero's on top"));
        return out;
    }
}
