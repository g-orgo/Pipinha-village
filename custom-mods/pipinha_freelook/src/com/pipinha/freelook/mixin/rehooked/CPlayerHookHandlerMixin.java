package com.pipinha.freelook.mixin.rehooked;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.oe.rehooked.handlers.hook.client.CPlayerHookHandler;
import com.pipinha.freelook.compat.SsCompat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;

/** ReHooked fires where the body faces, which over the shoulder is not where the crosshair is. */
@Mixin(value = CPlayerHookHandler.class, remap = false)
public abstract class CPlayerHookHandlerMixin {

    @WrapMethod(method = "shootFromRotation(FF)V")
    private void pipinha$shootAtCrosshair(float xRot, float yRot, Operation<Void> original) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null && SsCompat.faceCrosshair()) {
            original.call(player.getXRot(), player.getYRot());
        } else {
            original.call(xRot, yRot);
        }
    }
}
