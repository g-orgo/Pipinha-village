package com.pipinha.curiosfix.mixin.glide;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.pipinha.curiosfix.glide.ShownGlider;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Client players hold the worn paraglider while gliding with it, so vanilla, Paraglider, Punchy! and the
 * glide pose all draw it like one from the hotbar. The inventory and the server keep the real held item.
 */
@Mixin(Player.class)
public abstract class PlayerHandMixin {

    @ModifyReturnValue(method = "getItemBySlot", at = @At("RETURN"))
    private ItemStack pipinha$showWornGlider(ItemStack held, EquipmentSlot slot) {
        // Null while the super constructor runs.
        if (slot == EquipmentSlot.MAINHAND && this instanceof ShownGlider hands
                && hands.pipinha$shownGlider() != null && !hands.pipinha$shownGlider().isEmpty()) {
            return hands.pipinha$shownGlider();
        }
        return held;
    }
}
