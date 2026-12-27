package com.pipinha.curiosfix.mixin.glide;

import com.pipinha.curiosfix.glide.GliderSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The drop key would throw the selected item while the hands show the worn paraglider. */
@Mixin(Inventory.class)
public abstract class InventoryDropMixin {

    @Shadow
    @Final
    public Player player;

    @Inject(method = "removeFromSelected", at = @At("HEAD"), cancellable = true)
    private void pipinha$keepWhileGliding(boolean fullStack, CallbackInfoReturnable<ItemStack> cir) {
        if (GliderSlot.isGliding(player)) {
            cir.setReturnValue(ItemStack.EMPTY);
        }
    }
}
