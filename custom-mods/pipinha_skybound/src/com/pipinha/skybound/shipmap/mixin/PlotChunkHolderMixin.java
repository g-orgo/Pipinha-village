package com.pipinha.skybound.shipmap.mixin;

import com.pipinha.skybound.shipmap.BlockChanges;
import dev.ryanhcode.sable.sublevel.plot.PlotChunkHolder;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Tells the map when the drawing of a contraption is old. A lever or a door that only changes its state does not count. */
@Mixin(value = PlotChunkHolder.class, remap = false)
public abstract class PlotChunkHolderMixin implements BlockChanges {
    @Unique
    private int pipinha$blockChanges;

    @Inject(method = "handleBlockChange", at = @At("HEAD"))
    private void pipinha$countChange(int x, int y, int z, BlockState oldState, BlockState newState, CallbackInfo ci) {
        if (oldState.getBlock() != newState.getBlock()) {
            pipinha$blockChanges++;
        }
    }

    @Override
    public int pipinha$blockChanges() {
        return pipinha$blockChanges;
    }
}
