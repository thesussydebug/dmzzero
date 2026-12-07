package com.dmzzero.mixin;

import com.dmzzero.heal.AttachedBlocks;
import com.dmzzero.heal.DoubleBlocks;
import com.dmzzero.heal.HealBlame;
import com.dmzzero.heal.WorldHealing;
import com.dragonminez.common.init.entities.ki.AbstractKiProjectile;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = AbstractKiProjectile.class, remap = false)
public abstract class KiBlockHealMixin {
    @Unique
    private BlockState dmzzero$before;
    @Unique
    private DoubleBlocks.Taken dmzzero$other;

    @Shadow
    protected abstract boolean canKiDestroyBlock(BlockPos pos);

    @Inject(method = "setKiBlockToAir", at = @At("HEAD"), require = 0)
    private void dmzzero$beforeAir(BlockPos pos, int flags, CallbackInfoReturnable<Boolean> cir) {
        Level level = ((Entity) (Object) this).level();
        dmzzero$before = level.getBlockState(pos);
        dmzzero$takeOther(level, pos);
        dmzzero$breaking(level, pos);
    }

    @Inject(method = "setKiBlockToAir", at = @At("RETURN"), require = 0)
    private void dmzzero$remember(BlockPos pos, int flags, CallbackInfoReturnable<Boolean> cir) {
        dmzzero$record(pos, cir.getReturnValueZ());
    }

    @ModifyVariable(method = "destroyKiBlock", at = @At("HEAD"), argsOnly = true, ordinal = 0, require = 0)
    private boolean dmzzero$noDrops(boolean drop, BlockPos pos) {
        Level level = ((Entity) (Object) this).level();
        dmzzero$before = level.getBlockState(pos);
        dmzzero$takeOther(level, pos);
        dmzzero$breaking(level, pos);
        return drop && !(level instanceof ServerLevel server && WorldHealing.willRecord(server, pos, dmzzero$before, true));
    }

    @Inject(method = "destroyKiBlock", at = @At("RETURN"), require = 0)
    private void dmzzero$rememberBroken(BlockPos pos, boolean drop, CallbackInfoReturnable<Boolean> cir) {
        dmzzero$record(pos, cir.getReturnValueZ());
    }

    @Unique
    private void dmzzero$breaking(Level level, BlockPos pos) {
        AttachedBlocks.begin(level, pos, dmzzero$before, true, HealBlame.playerBehind((Entity) (Object) this));
    }

    @Unique
    private void dmzzero$takeOther(Level level, BlockPos pos) {
        dmzzero$other = level instanceof ServerLevel server && DoubleBlocks.half(dmzzero$before) && canKiDestroyBlock(pos)
                ? DoubleBlocks.takeOther(server, pos, dmzzero$before, true, HealBlame.playerBehind((Entity) (Object) this)) : null;
    }

    @Unique
    private void dmzzero$record(BlockPos pos, boolean changed) {
        AttachedBlocks.end(((Entity) (Object) this).level());
        BlockState before = dmzzero$before;
        DoubleBlocks.Taken other = dmzzero$other;
        dmzzero$before = null;
        dmzzero$other = null;
        if (before == null || !(((Entity) (Object) this).level() instanceof ServerLevel server)) return;
        if (changed) WorldHealing.record(server, pos, before, server.getBlockState(pos), true, HealBlame.playerBehind((Entity) (Object) this));
        else if (other != null) other.putBack(server);
    }
}
