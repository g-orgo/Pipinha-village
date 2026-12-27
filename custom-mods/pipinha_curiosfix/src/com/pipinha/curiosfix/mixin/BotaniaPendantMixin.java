package com.pipinha.curiosfix.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.pipinha.curiosfix.client.AccessoryDepth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/** Botania's pendants already move forward over a worn chestplate; clothing in Curios now counts as one. */
@Pseudo
@Mixin(targets = {
        "velrondevs.botania.common.item.equipment.bauble.CirrusAmuletItem$Renderer",
        "velrondevs.botania.common.item.equipment.bauble.CrimsonPendantItem$Renderer",
        "velrondevs.botania.common.item.equipment.bauble.PyroclastPendantItem$Renderer",
        "velrondevs.botania.common.item.equipment.bauble.SnowflakePendantItem$Renderer",
        "velrondevs.botania.common.item.equipment.bauble.TaintedBloodPendantItem$Renderer",
        "velrondevs.botania.common.item.equipment.bauble.ThirdEyeItem$Renderer",
        "velrondevs.botania.module.botaniaextras.item.PriestEmblemItem$Renderer"
}, remap = false)
public abstract class BotaniaPendantMixin {

    @WrapOperation(method = "doRender", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/LivingEntity;getItemBySlot(Lnet/minecraft/world/entity/EquipmentSlot;)Lnet/minecraft/world/item/ItemStack;"))
    private ItemStack pipinha$countCuriosClothing(LivingEntity entity, EquipmentSlot slot,
            Operation<ItemStack> original) {
        return AccessoryDepth.wornOrCurios(entity, slot, original.call(entity, slot));
    }
}
