package com.pipinha.society.mixin.memory;

import com.pipinha.society.memory.client.ModelNames;
import net.neoforged.neoforge.client.ClientHooks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ClientHooks.class, remap = false)
public abstract class ClientHooksMixin {
    @Inject(method = {"onModifyBakingResult", "onModelBake"}, at = @At("RETURN"))
    private static void pipinha$releaseNames(CallbackInfo ci) {
        ModelNames.release();
    }
}
