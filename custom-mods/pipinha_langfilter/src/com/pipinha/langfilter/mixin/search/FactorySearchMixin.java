package com.pipinha.langfilter.mixin.search;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.pipinha.langfilter.search.EnglishNames;
import net.createmod.catnip.lang.LangBuilder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// Create Factory Logistics replaces the stock keeper search with this one. The first string()
// is the title of the unsorted category; the second is the name being filtered.
@Mixin(targets = "ru.zznty.create_factory_abstractions.api.generic.search.GenericSearch", remap = false)
public abstract class FactorySearchMixin {
    @WrapOperation(
        method = "search",
        at = @At(value = "INVOKE", target = "Lnet/createmod/catnip/lang/LangBuilder;string()Ljava/lang/String;", ordinal = 1)
    )
    private static String pipinha_langfilter$bothNames(LangBuilder builder, Operation<String> original) {
        String text = EnglishNames.of(builder.component());
        String name = original.call(builder);
        return text == null ? name : name + "\n" + text;
    }
}
