package com.pipinha.langfilter.mixin.search;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.pipinha.langfilter.search.EnglishNames;
import dev.emi.emi.search.NameQuery;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// EMI item list. getText is only read by the search (index, unbaked stacks and regex).
@Mixin(value = NameQuery.class, remap = false)
public abstract class EmiNameQueryMixin {
    @ModifyReturnValue(method = "getText", at = @At("RETURN"))
    private static Component pipinha_langfilter$bothNames(Component name) {
        return EnglishNames.both(name);
    }
}
