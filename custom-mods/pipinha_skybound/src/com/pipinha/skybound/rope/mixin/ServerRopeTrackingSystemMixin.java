package com.pipinha.skybound.rope.mixin;

import com.pipinha.skybound.rope.RopeHelper;
import dev.simulated_team.simulated.content.blocks.rope.strand.server.ServerRopeTrackingSystem;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerRopeTrackingSystem.class)
public abstract class ServerRopeTrackingSystemMixin {
    @Shadow
    @Final
    private ServerLevel level;

    @Inject(method = "sendTrackingData", at = @At("HEAD"), cancellable = true)
    private void pipinha$sendPerStrand(int interpolationTick, CallbackInfo ci) {
        RopeHelper.sendTrackingData(this.level);
        ci.cancel();
    }
}
