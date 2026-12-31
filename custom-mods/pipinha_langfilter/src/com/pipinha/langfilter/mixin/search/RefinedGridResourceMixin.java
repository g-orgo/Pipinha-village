package com.pipinha.langfilter.mixin.search;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.pipinha.langfilter.search.EnglishNames;
import com.refinedmods.refinedstorage.common.api.RefinedStorageClientApi;
import com.refinedmods.refinedstorage.common.api.grid.view.AbstractGridResource;
import com.refinedmods.refinedstorage.common.api.support.resource.PlatformResourceKey;
import java.util.HashSet;
import java.util.Set;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

// Refined Storage grids. The names are asked again on every key typed, so they are built once.
@Mixin(value = AbstractGridResource.class, remap = false)
public abstract class RefinedGridResourceMixin {
    @Shadow
    @Final
    protected PlatformResourceKey resource;

    @Unique
    private Set<String> pipinha_langfilter$names;

    @ModifyReturnValue(method = "getSearchableNames", at = @At("RETURN"))
    private Set<String> pipinha_langfilter$addEnglish(Set<String> names) {
        if (names == null) {
            return null;
        }
        if (this.pipinha_langfilter$names == null) {
            String text = EnglishNames.of(
                RefinedStorageClientApi.INSTANCE.getResourceRendering(this.resource.getClass()).getDisplayName(this.resource)
            );
            Set<String> all = names;
            if (text != null) {
                all = new HashSet<>(names);
                all.add(text);
            }
            this.pipinha_langfilter$names = all;
        }
        return this.pipinha_langfilter$names;
    }
}
