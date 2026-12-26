package com.pipinha.curiosfix.mixin.wheel;

import com.pipinha.curiosfix.client.wheel.CurioWheel;
import com.pipinha.curiosfix.client.wheel.PetWheel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** While the Curios or the pet wheel is open the mouse moves its pointer and the view stays still. */
@Mixin(MouseHandler.class)
public abstract class MouseHandlerMixin {

    @Shadow
    private double accumulatedDX;
    @Shadow
    private double accumulatedDY;

    @Inject(method = "turnPlayer", at = @At("HEAD"), cancellable = true)
    private void pipinha$turnToWheel(double movementTime, CallbackInfo ci) {
        if (CurioWheel.isActive()) {
            double scale = Minecraft.getInstance().getWindow().getGuiScale();
            CurioWheel.movePointer(accumulatedDX / scale, accumulatedDY / scale);
            ci.cancel();
        } else if (PetWheel.isOpen()) {
            double scale = Minecraft.getInstance().getWindow().getGuiScale();
            PetWheel.movePointer(accumulatedDX / scale, accumulatedDY / scale);
            ci.cancel();
        }
    }
}
