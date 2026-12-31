package com.pipinha.lostcityfix.mixin;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.SlabType;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * KJ Foliage draws its decorative mushrooms and biome plants (client only, not real blocks) one full
 * block above the ground block, even when that block is a bottom slab, so they float half a block over
 * the Terrain Slabs. Every one of them is queued by addPlannedYaw, so the root is lowered there.
 */
@Pseudo
@Mixin(targets = "com.khaojee05.kjgrass.GrassMeshBuilder", remap = false)
public abstract class KjFoliageSlabPlantMixin {
    @Shadow(remap = false)
    @Final
    private ClientLevel world;

    @ModifyVariable(method = "addPlannedYaw(FFIIIIFFF)V", at = @At("HEAD"), argsOnly = true, ordinal = 2, remap = false)
    private float pipinha$rootOnSlab(float root, float x, float z, int groundY) {
        // Roots already at or below the middle of the ground block are not standing on its full-height top
        if (root <= groundY + 0.5F) {
            return root;
        }
        BlockState ground = this.world.getBlockState(new BlockPos(Mth.floor(x), groundY, Mth.floor(z)));
        boolean bottomSlab = ground.hasProperty(BlockStateProperties.SLAB_TYPE)
                && ground.getValue(BlockStateProperties.SLAB_TYPE) == SlabType.BOTTOM;
        return bottomSlab ? root - 0.5F : root;
    }
}
