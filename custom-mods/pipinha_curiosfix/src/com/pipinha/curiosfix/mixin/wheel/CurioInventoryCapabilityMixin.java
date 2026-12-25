package com.pipinha.curiosfix.mixin.wheel;

import java.util.LinkedHashMap;
import java.util.Map;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.pipinha.curiosfix.wheel.ToolSlots;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler;
import top.theillusivec4.curios.common.capability.CurioInventoryCapability;

/**
 * getEquippedCurios ignores Curios' inactive slots, and Relics, Quark, Botania and our own lantern
 * light read worn items from it. Items stored in the tools slots are not worn, so they are left out.
 */
@Mixin(value = CurioInventoryCapability.class, remap = false)
public abstract class CurioInventoryCapabilityMixin {

    @WrapOperation(
            method = "getEquippedCurios",
            at = @At(
                    value = "INVOKE",
                    target = "Ltop/theillusivec4/curios/common/capability/CurioInventoryCapability;getCurios()Ljava/util/Map;"))
    private Map<String, ICurioStacksHandler> pipinha$withoutTools(CurioInventoryCapability self,
            Operation<Map<String, ICurioStacksHandler>> original) {
        Map<String, ICurioStacksHandler> curios = new LinkedHashMap<>(original.call(self));
        curios.remove(ToolSlots.ID);
        return curios;
    }
}
