package com.pipinha.skybound.voidliquid.mixin;

import com.pipinha.skybound.voidliquid.VoidLiquids;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FlowingFluid.class)
public abstract class FlowingFluidMixin {
    @Inject(method = "spreadTo", at = @At("HEAD"), cancellable = true)
    private void pipinha$endAtTheIsland(LevelAccessor level, BlockPos pos, BlockState state, Direction direction,
            FluidState fluid, CallbackInfo info) {
        if (level instanceof ServerLevel server && VoidLiquids.isLost(server, pos)) {
            info.cancel();
        }
    }
}
