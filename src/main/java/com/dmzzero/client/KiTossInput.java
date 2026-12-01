package com.dmzzero.client;

import com.dmzzero.network.KiTossC2S;
import com.dmzzero.network.ZeroNetwork;
import com.dragonminez.client.systems.kishare.KiShareInput;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;

// dmz's ki sharing chord (ctrl+alt) with a left click instead of a held right click
public final class KiTossInput {
    // the server checks the real range from its config
    private static final double PICK_RANGE = 64;
    private static final int RESEND_TICKS = 5;
    private static long lastSent = -100;

    private KiTossInput() {
    }

    public static boolean ready() {
        Minecraft mc = Minecraft.getInstance();
        return KiShareInput.isChordDown() && mc.player != null && mc.getConnection() != null
                && ZeroNetwork.CHANNEL.isRemotePresent(mc.getConnection().getConnection());
    }

    public static boolean click() {
        if (!ready()) return false;
        LocalPlayer player = Minecraft.getInstance().player;
        player.swing(InteractionHand.MAIN_HAND);
        Player target = KiShareInput.pickTarget(player, PICK_RANGE);
        long now = player.level().getGameTime();
        if (target != null && now - lastSent >= RESEND_TICKS) {
            lastSent = now;
            send(target.getId());
        }
        return true;
    }

    static void send(int targetId) {
        ZeroNetwork.CHANNEL.sendToServer(new KiTossC2S(targetId));
    }
}
