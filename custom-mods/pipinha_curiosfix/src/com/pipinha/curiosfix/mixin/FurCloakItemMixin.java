package com.pipinha.curiosfix.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.pipinha.curiosfix.client.CuriosArmorLayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/** Wilder Nature hides a fur cloak worn in Curios while any chestplate is on. Both show now. */
@Pseudo
@Mixin(targets = "net.satisfy.wildernature.core.item.FurCloakItem")
public abstract class FurCloakItemMixin {

    @ModifyReturnValue(
            method = "isVisibleOn(Lnet/minecraft/world/entity/LivingEntity;)Z", at = @At("RETURN"), remap = false)
    private static boolean pipinha$overChestplate(boolean visible, LivingEntity entity) {
        return visible || CuriosArmorLayer.hasVisible(entity,
                stack -> BuiltInRegistries.ITEM.getKey(stack.getItem()).toString().equals("wildernature:fur_cloak"));
    }
}
