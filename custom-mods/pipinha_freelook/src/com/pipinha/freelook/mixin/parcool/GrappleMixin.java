package com.pipinha.freelook.mixin.parcool;

import com.alrex.parcool.common.action.impl.Grapple;
import com.pipinha.freelook.compat.SsCompat;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The pendulum hook flies where the body faces, which over the shoulder is not where the crosshair is. */
@Mixin(value = Grapple.class, remap = false)
public abstract class GrappleMixin {

    @Inject(method = "prepareThrow", at = @At("HEAD"))
    private void pipinha$throwAtCrosshair(Player player, CallbackInfo ci) {
        if (player == Minecraft.getInstance().player) {
            SsCompat.faceCrosshair();
        }
    }
}
