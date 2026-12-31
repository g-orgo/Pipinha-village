package com.pipinha.lostcityfix.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.SlabType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Terrain Slabs lets a snow layer sit on a slab and draws it resting there. On a later snowfall
 * Snow! Real Magic! would also convert that slab to its snow-covered block, leaving the first layer
 * floating above it. A bottom slab that already has snow on top is left as it is.
 */
@Pseudo
@Mixin(targets = "snownee.snow.Hooks", remap = false)
public abstract class SnowRealMagicSlabMixin {
    @Inject(method = "convert(Lnet/minecraft/world/level/LevelAccessor;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;IIZZ)Z",
            at = @At("HEAD"), cancellable = true, remap = false)
    private static void pipinha$keepSnowedSlab(LevelAccessor level, BlockPos pos, BlockState state, int layers, int flags,
            boolean placeOnBlock, boolean checkSurvival, CallbackInfoReturnable<Boolean> cir) {
        if (state.hasProperty(BlockStateProperties.SLAB_TYPE)
                && state.getValue(BlockStateProperties.SLAB_TYPE) == SlabType.BOTTOM
                && level.getBlockState(pos.above()).getBlock() instanceof SnowLayerBlock) {
            cir.setReturnValue(false);
        }
    }
}
