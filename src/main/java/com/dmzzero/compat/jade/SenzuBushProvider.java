package com.dmzzero.compat.jade;

import com.dmzzero.DMZZero;
import com.dmzzero.client.ClientSenzuBush;
import com.dmzzero.network.SenzuBushInfoC2S;
import com.dmzzero.network.ZeroNetwork;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.config.IPluginConfig;

// looking at a senzu bush: "Ripe" or the hours it has left, and whose it is. the server's answer comes back a moment
// after the first look, so the lines appear then. a bush nobody tracks gets none
public final class SenzuBushProvider implements IBlockComponentProvider {
    static final ResourceLocation ID = new ResourceLocation(DMZZero.MOD_ID, "senzu_bush");

    @Override
    public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
        BlockPos pos = accessor.getPosition();
        long now = accessor.getLevel().getGameTime();
        if (ClientSenzuBush.due(pos, now)) ZeroNetwork.CHANNEL.sendToServer(new SenzuBushInfoC2S(pos));
        ClientSenzuBush.Info info = ClientSenzuBush.get(pos, now);
        if (info == null || !info.tracked()) return;
        if (info.hours() == 0) tooltip.add(Component.translatableWithFallback("jade.dmzzero.senzu_bush.ripe", "Ripe").withStyle(ChatFormatting.GREEN));
        else tooltip.add(Component.translatableWithFallback("jade.dmzzero.senzu_bush.growing", "Ripe in about %s in-game hours", info.hours()));
        if (!info.owner().isEmpty()) tooltip.add(Component.translatableWithFallback("jade.dmzzero.senzu_bush.owner", "Planted by %s", info.owner()));
    }

    @Override
    public ResourceLocation getUid() {
        return ID;
    }
}
