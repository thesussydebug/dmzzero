package com.dmzzero.mixin;

import com.dmzzero.compat.CompassSearch;
import com.mojang.datafixers.util.Pair;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacement;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Pseudo
@Mixin(targets = "com.chaosthedude.explorerscompass.worker.StructureSearchWorker", remap = false)
public abstract class CompassSearchMixin {
    @Shadow
    protected ServerLevel level;
    @Shadow
    protected BlockPos startPos;
    @Shadow
    protected BlockPos currentPos;
    @Shadow
    protected StructurePlacement placement;
    @Shadow
    protected List<Structure> structureSet;
    @Shadow
    protected List<BlockPos> prevPos;
    @Shadow
    protected boolean finished;

    @Shadow
    protected abstract void succeed(BlockPos pos, Structure structure);

    @Shadow
    protected abstract void fail();

    @Inject(method = "start", at = @At(value = "INVOKE",
            target = "Lnet/minecraftforge/common/WorldWorkerManager;addWorker(Lnet/minecraftforge/common/WorldWorkerManager$IWorker;)V"),
            cancellable = true, require = 0)
    private void dmzzero$unique(CallbackInfo ci) {
        if (finished || !CompassSearch.handles(placement)) return;
        ci.cancel();
        Pair<BlockPos, Structure> found = CompassSearch.find(level, structureSet, startPos, prevPos);
        if (found == null) {
            fail();
            return;
        }
        currentPos = found.getFirst();
        prevPos.add(found.getFirst());
        succeed(found.getFirst(), found.getSecond());
    }
}
