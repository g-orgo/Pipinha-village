package com.pipinha.skybound.hook.mixin;

import com.pipinha.skybound.hook.Hanging;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The slot of the second hand is closed, in any screen, while that hand holds the chain of a hook. */
@Mixin(Slot.class)
public abstract class HangingSlotMixin {
    @Shadow
    @Final
    public Container container;

    @Inject(method = "mayPickup", at = @At("HEAD"), cancellable = true)
    private void pipinha$keepSecondHand(Player player, CallbackInfoReturnable<Boolean> cir) {
        if (Hanging.isLocked(player, (Slot) (Object) this)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "mayPlace", at = @At("HEAD"), cancellable = true)
    private void pipinha$fillSecondHand(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (this.container instanceof Inventory inventory
                && Hanging.isLocked(inventory.player, (Slot) (Object) this)) {
            cir.setReturnValue(false);
        }
    }
}
