package com.pipinha.skybound.rope.mixin;

import com.pipinha.skybound.rope.RopeHelper;
import dev.ryanhcode.sable.sublevel.SubLevel;
import dev.simulated_team.simulated.content.blocks.rope.RopeStrandHolderBehavior;
import dev.simulated_team.simulated.content.blocks.rope.rope_connector.RopeConnectorBlockEntity;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(RopeConnectorBlockEntity.class)
public abstract class RopeConnectorBlockEntityMixin {
    @Shadow
    private RopeStrandHolderBehavior ropeHolder;

    @Inject(method = "getRenderBoundingBox", at = @At("HEAD"), cancellable = true)
    private void pipinha$multiBoundingBox(CallbackInfoReturnable<AABB> cir) {
        if (this.ropeHolder == null) {
            return;
        }
        AABB bounds = RopeHelper.clientBounds(this.ropeHolder);
        if (bounds != null) {
            cir.setReturnValue(bounds.inflate(RopeConnectorBlockEntity.RENDER_BOUNDING_BOX_INFLATION));
            cir.cancel();
        }
    }

    public Iterable<SubLevel> sable$getConnectionDependencies() {
        return RopeHelper.getConnectionDependencies(this.ropeHolder);
    }
}
