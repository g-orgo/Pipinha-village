package com.pipinha.skybound.kinetic.mixin;

import com.pipinha.skybound.kinetic.ContraptionStress;
import com.simibubi.create.content.kinetics.KineticNetwork;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** addSilently is only used for blocks restored from the save. */
@Mixin(value = KineticNetwork.class, remap = false)
public abstract class KineticNetworkRestoreMixin {

    @Inject(method = "addSilently", at = @At("RETURN"))
    private void pipinha$onRestored(KineticBlockEntity block, float lastCapacity, float lastStress, CallbackInfo ci) {
        ContraptionStress.onRestored((KineticNetwork) (Object) this, block);
    }
}
