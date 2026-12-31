package com.pipinha.skybound.parcool.mixin;

import com.alrex.parcool.api.ParCoolAttributes;
import com.alrex.parcool.api.client.gui.StaminaDisplayContext;
import com.alrex.parcool.client.hud.stamina.LightStaminaHUD;
import com.alrex.parcool.common.Parkourability;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.pipinha.skybound.stamina.StaminaBarScale;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Extra stamina only makes the first icon last longer; the bar keeps its size and the other icons their worth. */
@Mixin(LightStaminaHUD.class)
public abstract class StaminaBarMixin {
    @WrapOperation(
            method = "render",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/util/Mth;lerp(DDD)D"))
    private double pipinha$bonusInFirstIcon(double delta, double start, double end, Operation<Double> original,
            @Local(argsOnly = true) Parkourability parkourability,
            @Local(argsOnly = true, ordinal = 0) StaminaDisplayContext current) {
        double base = parkourability.player().getAttributeBaseValue(ParCoolAttributes.MAX_STAMINA);
        return StaminaBarScale.shown(original.call(delta, start, end), current.maxValue(), base);
    }
}
