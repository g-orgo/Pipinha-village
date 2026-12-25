package com.pipinha.society.mixin.compat;

import club.iananderson.seasonhud.impl.season.mods.sereneseasons.SereneSeasonsHelper;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.pipinha.society.season.SeasonState;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The whole region is in rain or dry, so the HUD says so in the snow too. */
@Mixin(value = SereneSeasonsHelper.class, remap = false)
public abstract class SereneSeasonsHelperMixin {

    @ModifyReturnValue(method = "isTropicalSeason", at = @At("RETURN"))
    private boolean society$tropicalRegion(boolean original, Player player) {
        return original || SeasonState.tropicalRegion;
    }
}
