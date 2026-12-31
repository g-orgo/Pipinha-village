package com.pipinha.skybound.hook.mixin;

import com.pipinha.skybound.hook.Hanging;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The swap key moves the item of the second hand without asking its slot. */
@Mixin(AbstractContainerMenu.class)
public abstract class HangingMenuMixin {
    @Inject(method = "doClick", at = @At("HEAD"), cancellable = true)
    private void pipinha$keepSecondHand(int slotId, int button, ClickType type, Player player, CallbackInfo ci) {
        if (type == ClickType.SWAP && button == Inventory.SLOT_OFFHAND && Hanging.isHanging(player)) {
            ci.cancel();
        }
    }
}
