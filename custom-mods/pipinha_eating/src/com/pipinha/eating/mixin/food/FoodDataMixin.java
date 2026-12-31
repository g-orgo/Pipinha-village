package com.pipinha.eating.mixin.food;

import net.minecraft.world.food.FoodData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Slows hunger for the pack's long day (about 36 real minutes): every hunger cost, from vanilla
 * or any mod (sprinting, jumping, healing, cold, ultimine), goes through addExhaustion.
 * Negative amounts are mod effects that give hunger back, so they stay whole.
 */
@Mixin(FoodData.class)
public abstract class FoodDataMixin {
    @Unique
    private static final float PIPINHA$HUNGER_RATE = 0.15F;

    @ModifyVariable(method = "addExhaustion", at = @At("HEAD"), argsOnly = true)
    private float pipinha$slowHunger(float amount) {
        return amount > 0.0F ? amount * PIPINHA$HUNGER_RATE : amount;
    }
}
