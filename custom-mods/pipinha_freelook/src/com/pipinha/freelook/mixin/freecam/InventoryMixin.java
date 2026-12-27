package com.pipinha.freelook.mixin.freecam;

import com.pipinha.freelook.compat.FreecamCompat;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The mouse wheel does not change the item held by the player left behind. */
@Mixin(Inventory.class)
public abstract class InventoryMixin {

    @Shadow
    @Final
    public Player player;

    @Inject(method = "swapPaint", at = @At("HEAD"), cancellable = true)
    private void pipinha$keepHeldItem(double direction, CallbackInfo ci) {
        if (this.player == Minecraft.getInstance().player && FreecamCompat.blocksInteraction()) {
            ci.cancel();
        }
    }
}
