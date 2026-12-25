package com.pipinha.skybound.voidfog.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.pipinha.skybound.voidfog.VoidFog;
import net.minecraft.client.multiplayer.ClientLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** No dark disc below Y 63 and no dark sky near the bottom of the world: there is no ground in the floating islands. */
@Mixin(ClientLevel.ClientLevelData.class)
public abstract class VoidHorizonMixin {
    @ModifyReturnValue(method = "getHorizonHeight", at = @At("RETURN"))
    private double skybound$noHorizonDisc(double height) {
        return VoidFog.inVoidWorld() ? -4096.0 : height;
    }

    @ModifyReturnValue(method = "getClearColorScale", at = @At("RETURN"))
    private float skybound$noDarkSky(float scale) {
        return VoidFog.inVoidWorld() ? 1.0F : scale;
    }
}
