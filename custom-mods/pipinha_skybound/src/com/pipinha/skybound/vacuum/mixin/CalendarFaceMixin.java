package com.pipinha.skybound.vacuum.mixin;

import com.pipinha.skybound.vacuum.VacuumBiome;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The calendar shows in the vacuum the face Serene Seasons gives it in a dimension without seasons. */
@Pseudo
@Mixin(targets = "sereneseasons.init.ModClient$2", remap = false)
public abstract class CalendarFaceMixin {
    private static final float NO_SEASON = 2.0F;

    @Inject(method = "unclampedCall", at = @At("HEAD"), cancellable = true)
    private void skybound$noSeason(ItemStack stack, ClientLevel level, LivingEntity entity, int seed,
                                   CallbackInfoReturnable<Float> cir) {
        Entity holder = entity != null ? entity : stack.getFrame();
        if (holder != null && VacuumBiome.isVacuum(holder.level(), holder.blockPosition())) {
            cir.setReturnValue(NO_SEASON);
        }
    }
}
