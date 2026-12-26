package com.pipinha.freelook.mixin.freecam;

import com.pipinha.freelook.compat.FreecamCompat;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Freecam cancels attacks and clicks on blocks, but not using the held item in the air (eating, throwing). */
@Mixin(Minecraft.class)
public abstract class MinecraftMixin {

    @Inject(method = "startUseItem", at = @At("HEAD"), cancellable = true)
    private void pipinha$noItemUseInFreecam(CallbackInfo ci) {
        if (FreecamCompat.blocksInteraction()) {
            ci.cancel();
        }
    }
}
