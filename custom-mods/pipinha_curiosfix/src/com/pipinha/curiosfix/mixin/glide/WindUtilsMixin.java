package com.pipinha.curiosfix.mixin.glide;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.pipinha.curiosfix.glide.GliderSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import tictim.paraglider.wind.WindUtils;

/** Updrafts also form around players that wear the paraglider in the Curios slot. */
@Mixin(value = WindUtils.class, remap = false)
public abstract class WindUtilsMixin {

    @WrapOperation(method = "updateWind", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/player/Player;getMainHandItem()Lnet/minecraft/world/item/ItemStack;"))
    private static ItemStack pipinha$wornGlider(Player player, Operation<ItemStack> original) {
        return GliderSlot.forWind(player, original.call(player));
    }
}
