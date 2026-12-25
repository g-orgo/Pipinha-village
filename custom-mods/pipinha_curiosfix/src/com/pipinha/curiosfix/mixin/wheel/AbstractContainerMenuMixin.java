package com.pipinha.curiosfix.mixin.wheel;

import com.pipinha.curiosfix.wheel.HandLinks;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Number keys move a hotbar item without asking its slot, so linked ones are stopped here. */
@Mixin(AbstractContainerMenu.class)
public abstract class AbstractContainerMenuMixin {

    @Inject(method = "doClick", at = @At("HEAD"), cancellable = true)
    private void pipinha$keepLinkedItem(int slotId, int button, ClickType type, Player player, CallbackInfo ci) {
        if (type == ClickType.SWAP && HandLinks.isLocked(player, button)) {
            ci.cancel();
        }
    }
}
