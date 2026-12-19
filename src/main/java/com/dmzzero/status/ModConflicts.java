package com.dmzzero.status;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

public final class ModConflicts {
    public record Facts(boolean ultraFrom070, boolean ultraPotential, boolean moonOn, boolean moonWithPlus, boolean plusSky, boolean plusShared,
                        boolean ultraStillOn, boolean senzuKept, boolean zeroTraining, boolean ultraClash) {
    }

    public record Conflict(String key, String english) {
    }

    public record Mod(String id, String name, boolean clientOnly, Function<Facts, List<Conflict>> conflicts) {
    }

    public static final List<Mod> MODS = List.of(
            new Mod("dmzrevamp", "Overhaul", false, f -> List.of(
                    new Conflict("overhaulClash", "Beam clashes: Overhaul has priority, so helpers count through its team clash instead of DMZ Zero's combined beams"),
                    new Conflict("overhaulSets", "Advanced and Ultimate ki attacks: Overhaul's limit has priority over DMZ Zero's technique sets"))),
            new Mod("dmzultra", "DMZ Ultra", false, ModConflicts::ultra),
            new Mod("dmzplus", "DragonMine Z Plus", false, ModConflicts::plus),
            new Mod("sophisticatedbackpacks", "Sophisticated Backpacks", false, f -> List.of(f.senzuKept()
                    ? new Conflict("backpacks", "Feeding Upgrade: DMZ Zero has priority, so the upgrade never feeds you senzu beans")
                    : new Conflict("backpacksOff", "Feeding Upgrade: Sophisticated Backpacks has priority, so the upgrade may feed you senzu beans"))),
            new Mod("dmzfaulconerscore", "DMZ Faulconer Score", false, f -> List.of(
                    new Conflict("faulconerMusic", "Fight music: DMZ Faulconer Score has priority, so DMZ Zero's stays off while its music is on"))),
            new Mod("distanthorizons", "Distant Horizons", true, f -> List.of(
                    new Conflict("distantHorizons", "Clouds: Distant Horizons has priority, so beams don't part them"))));

    private ModConflicts() {
    }

    private static List<Conflict> plus(Facts f) {
        if (!f.plusSky()) return List.of(new Conflict("moonZero", "The moon: DMZ Zero has priority, since Plus's space is switched off"));
        if (f.plusShared()) return List.of(new Conflict("moonShared", "The moon: both apply, and the two mods destroy and restore it together"));
        return List.of(f.moonOn() && f.moonWithPlus()
                ? new Conflict("moonBoth", "The moon: both apply, so DMZ Zero can destroy it while Plus still draws it")
                : new Conflict("moonPlus", "The moon: DragonMine Z Plus has priority, and ki attacks can't destroy it"));
    }

    public static List<Mod> checked(boolean dedicatedServer) {
        return MODS.stream().filter(m -> !(dedicatedServer && m.clientOnly())).toList();
    }

    public static List<String> clientIds() {
        return MODS.stream().filter(Mod::clientOnly).map(Mod::id).toList();
    }

    private static List<Conflict> ultra(Facts f) {
        List<Conflict> out = new ArrayList<>();
        if (f.ultraFrom070()) {
            out.add(f.zeroTraining() ? new Conflict("zeroTraining", "Time Chamber training: DMZ Zero's has priority on K, and Mr. Popo still offers DMZ Ultra's")
                    : new Conflict("ultraTraining", "Time Chamber training: DMZ Ultra's has priority, and DMZ Zero's is off"));
            out.add(f.ultraPotential() ? new Conflict("ultraPotential", "Potential: DMZ Ultra's has priority, and DMZ Zero's is off")
                    : f.ultraStillOn() ? new Conflict("bothPotential", "Potential: both apply, since DMZ Zero couldn't switch DMZ Ultra's off")
                    : new Conflict("zeroPotential", "Potential: DMZ Zero's has priority, and DMZ Ultra's is off"));
        }
        if (f.ultraClash()) out.add(new Conflict("ultraClash", "Beam clashes: DMZ Ultra has priority, so DMZ Zero's beam clash effects don't show"));
        out.add(new Conflict("ultraVehicles", "Vehicle speed: both apply, and DMZ Zero's setting multiplies DMZ Ultra's speed"));
        return out;
    }
}
