package com.dmzzero.potential;

import com.dmzzero.DMZZero;
import com.dmzzero.kishare.TossMath;
import com.dmzzero.network.PartyPotentialS2C;
import com.dmzzero.network.ZeroNetwork;
import com.dragonminez.common.quest.PartyManager;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID)
public final class PartyPotential {
    public static final int MAX_MEMBERS = 64;
    private static final long WAIT_TICKS = 20;
    private static final TossMath.Cooldowns WAITS = new TossMath.Cooldowns();

    private PartyPotential() {
    }

    public static String request(ServerPlayer asker) {
        long now = asker.server.getTickCount();
        if (WAITS.remaining(asker.getUUID(), now) > 0) return "wait";
        WAITS.start(asker.getUUID(), now, WAIT_TICKS);
        if (!PartyManager.isInParty(asker)) return "no_party";
        ZeroNetwork.send(asker, new PartyPotentialS2C(of(PartyManager.getAllPartyMembers(asker), asker)));
        return "sent";
    }

    public static Map<UUID, Integer> of(List<ServerPlayer> members, ServerPlayer asker) {
        Map<UUID, Integer> out = new LinkedHashMap<>();
        for (ServerPlayer member : members) {
            if (member == asker || out.size() >= MAX_MEMBERS) continue;
            int potential = PotentialService.effective(member);
            if (Potential.isValid(potential)) out.put(member.getUUID(), potential);
        }
        return out;
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        WAITS.clear();
    }
}
