package com.pipinha.freelook.mixin.rehooked;

import com.oe.rehooked.utils.VectorHelper;
import com.pipinha.freelook.compat.SsCompat;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The hook to let go of is the one under the crosshair. */
@Mixin(value = VectorHelper.class, remap = false)
public abstract class VectorHelperMixin {

    @Inject(method = "acquireLookTarget", at = @At("HEAD"))
    private static void pipinha$aimWithCrosshair(
            Class<?> type, Player seeker, double radius, CallbackInfoReturnable<Optional<?>> cir) {
        if (seeker == Minecraft.getInstance().player) {
            SsCompat.faceCrosshair();
        }
    }
}
