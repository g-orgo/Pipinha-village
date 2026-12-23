package com.pipinha.lostcityfix.mixin;

import io.github.chakyl.sunrisegardening.event.FarmlandEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.Projectile;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Sunrise Gardening waters the soil hit by a splash water bottle and reads the level from the thrower. A potion fired
 * by a dispenser (mineshaft traps included) has no thrower and crashed the server. The owner is only used for its
 * level, so the potion itself stands in for it.
 */
@Mixin(value = FarmlandEvents.class, remap = false)
public abstract class SunriseSplashOwnerMixin {
    @Redirect(
            method = "onSplashWaterBottleHitEvent",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/projectile/Projectile;getOwner()Lnet/minecraft/world/entity/Entity;")
    )
    private static Entity pipinha$ownerOrPotion(Projectile potion) {
        Entity owner = potion.getOwner();
        return owner != null ? owner : potion;
    }
}
