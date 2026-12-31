package com.pipinha.skybound.rope.mixin;

import com.pipinha.skybound.rope.RopeHelper;
import dev.ryanhcode.sable.sublevel.SubLevel;
import dev.simulated_team.simulated.content.blocks.rope.RopeStrandHolderBehavior;
import dev.simulated_team.simulated.content.blocks.rope.rope_winch.RopeWinchBlockEntity;
import dev.simulated_team.simulated.content.blocks.rope.strand.server.ServerRopeStrand;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(RopeWinchBlockEntity.class)
public abstract class RopeWinchBlockEntityMixin {
    @Shadow
    private RopeStrandHolderBehavior ropeHolder;

    @Shadow
    private void updateRopeStrandExtension(ServerRopeStrand strand) {
        throw new AssertionError();
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void pipinha$reelEveryRope(CallbackInfo ci) {
        if (this.ropeHolder == null) {
            return;
        }
        Level level = ((BlockEntity) (Object) this).getLevel();
        if (level == null || level.isClientSide || !this.ropeHolder.ownsRope()) {
            return;
        }
        ServerRopeStrand primary = this.ropeHolder.getOwnedStrand();
        for (ServerRopeStrand strand : RopeHelper.ownedStrands(this.ropeHolder)) {
            if (strand != primary) {
                this.updateRopeStrandExtension(strand);
            }
        }
    }

    @Inject(method = "getRenderBoundingBox", at = @At("HEAD"), cancellable = true)
    private void pipinha$multiBoundingBox(CallbackInfoReturnable<AABB> cir) {
        if (this.ropeHolder == null) {
            return;
        }
        AABB bounds = RopeHelper.clientBounds(this.ropeHolder);
        if (bounds != null) {
            cir.setReturnValue(bounds.inflate(3.0));
            cir.cancel();
        }
    }

    @Inject(method = "getCurrentValue", at = @At("HEAD"), cancellable = true)
    private void pipinha$maxRopeLength(CallbackInfoReturnable<Integer> cir) {
        if (this.ropeHolder == null) {
            return;
        }
        int max = 0;
        for (ServerRopeStrand strand : RopeHelper.ownedStrands(this.ropeHolder)) {
            max = Math.max(max, (int) strand.getCurrentExtension());
        }
        cir.setReturnValue(max);
        cir.cancel();
    }

    public Iterable<SubLevel> sable$getConnectionDependencies() {
        return RopeHelper.getConnectionDependencies(this.ropeHolder);
    }
}
