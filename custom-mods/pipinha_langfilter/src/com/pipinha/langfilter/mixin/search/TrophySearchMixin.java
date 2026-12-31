package com.pipinha.langfilter.mixin.search;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.pipinha.langfilter.search.EnglishNames;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// Trofers trophy selection (creative).
@Mixin(targets = "trofers.trophy.TrophySearchTreeManager", remap = false)
public abstract class TrophySearchMixin {
    @WrapOperation(
        method = "getNames",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/network/chat/Component;getString()Ljava/lang/String;")
    )
    private static String pipinha_langfilter$bothNames(Component name, Operation<String> original) {
        return original.call(EnglishNames.both(name));
    }
}
