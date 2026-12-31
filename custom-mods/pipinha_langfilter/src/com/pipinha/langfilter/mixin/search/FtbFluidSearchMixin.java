package com.pipinha.langfilter.mixin.search;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.pipinha.langfilter.search.EnglishNames;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// FTB Library fluid selectors.
@Mixin(
    targets = {
        "dev.ftb.mods.ftblibrary.config.ui.resource.ModalFluidStackSelector$FluidStackButton",
        "dev.ftb.mods.ftblibrary.config.ui.resource.SelectFluidScreen$FluidStackButton"
    },
    remap = false
)
public abstract class FtbFluidSearchMixin {
    @ModifyExpressionValue(
        method = "shouldAdd",
        at = @At(
            value = "INVOKE",
            target = "Ldev/architectury/fluid/FluidStack;getName()Lnet/minecraft/network/chat/Component;"
        )
    )
    private Component pipinha_langfilter$bothNames(Component name) {
        return EnglishNames.both(name);
    }
}
