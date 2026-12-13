package com.dmzzero.garden;

import com.dmzzero.ZeroConfig;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;

public final class SenzuBushItem extends BlockItem {
    public SenzuBushItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player != null && !context.getLevel().isClientSide()) {
            player.displayClientMessage(ZeroConfig.SERVER.senzuGarden.get()
                    ? Component.translatableWithFallback("message.dmzzero.senzu.soil", "A senzu bush goes on farmland.")
                    : Component.translatableWithFallback("message.dmzzero.senzu.off", "This server has the senzu garden turned off."), true);
        }
        return InteractionResult.FAIL;
    }
}
