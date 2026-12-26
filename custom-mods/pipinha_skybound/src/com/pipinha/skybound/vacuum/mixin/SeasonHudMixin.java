package com.pipinha.skybound.vacuum.mixin;

import com.pipinha.skybound.vacuum.VacuumBiome;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The season leaves the screen and the minimap in the vacuum, as it does in a dimension without seasons. */
@Pseudo
@Mixin(targets = "club.iananderson.seasonhud.Common", remap = false)
public abstract class SeasonHudMixin {
    @Inject(method = "hideHudInCurrentDimension", at = @At("HEAD"), cancellable = true)
    private static void skybound$noSeason(Minecraft minecraft, CallbackInfoReturnable<Boolean> cir) {
        if (minecraft.player != null
                && VacuumBiome.isVacuum(minecraft.player.level(), minecraft.player.blockPosition())) {
            cir.setReturnValue(true);
        }
    }
}
