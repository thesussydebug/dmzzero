package com.dmzzero.garden;

import com.dmzzero.ZeroConfig;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;

// planting goes through SenzuGarden's click handler, as a bean does, so the bush is tracked and counts toward the
// planter's limit. a click that handler leaves alone places nothing, or an untracked bush would stand there
public final class SenzuBushItem extends BlockItem {
    public SenzuBushItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player != null && !context.getLevel().isClientSide() && ZeroConfig.SERVER.senzuGarden.get()) {
            player.displayClientMessage(Component.translatableWithFallback("message.dmzzero.senzu.soil", "A senzu bush goes on farmland."), true);
        }
        return InteractionResult.FAIL;
    }
}
