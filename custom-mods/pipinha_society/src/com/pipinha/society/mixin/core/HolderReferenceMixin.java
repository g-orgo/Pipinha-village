package com.pipinha.society.mixin.core;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.pipinha.society.season.SeasonPlans;
import com.pipinha.society.season.SeasonState;
import net.minecraft.core.Holder;
import net.minecraft.tags.TagKey;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import sereneseasons.init.ModTags;

/**
 * In a tropical region the biomes count as tropical for whoever asks (Serene Seasons, SeasonHUD, LSO, leaves). Tag
 * checks are very frequent, so outside those regions this costs one boolean read.
 */
@Mixin(Holder.Reference.class)
public abstract class HolderReferenceMixin {

    @ModifyReturnValue(method = "is(Lnet/minecraft/tags/TagKey;)Z", at = @At("RETURN"))
    private boolean society$tropicalRegion(boolean original, TagKey<?> tag) {
        return original || SeasonState.tropicalRegion && tag == ModTags.Biomes.TROPICAL_BIOMES
                && SeasonPlans.convertsToTropical((Holder<?>) this);
    }
}
