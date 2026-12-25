package com.pipinha.curiosfix.mixin.wheel;

import com.pipinha.curiosfix.wheel.HandLinks;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Curios items in use from the hotbar cannot be picked up in any screen. */
@Mixin(Slot.class)
public abstract class SlotMixin {

    @Shadow
    @Final
    public Container container;

    @Shadow
    public abstract int getContainerSlot();

    @Inject(method = "mayPickup", at = @At("HEAD"), cancellable = true)
    private void pipinha$keepLinkedItem(Player player, CallbackInfoReturnable<Boolean> cir) {
        if (player != null && container == player.getInventory() && HandLinks.isLocked(player, getContainerSlot())) {
            cir.setReturnValue(false);
        }
    }
}
