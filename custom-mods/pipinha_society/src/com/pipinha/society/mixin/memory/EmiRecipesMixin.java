package com.pipinha.society.mixin.memory;

import com.pipinha.society.memory.client.EmiStackPool;
import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.registry.EmiRecipes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = EmiRecipes.class, remap = false)
public abstract class EmiRecipesMixin {
    @Inject(method = "clear", at = @At("HEAD"))
    private static void pipinha$resetPool(CallbackInfo ci) {
        EmiStackPool.reset();
    }

    @Inject(method = "addRecipe", at = @At("HEAD"))
    private static void pipinha$shareStacks(EmiRecipe recipe, CallbackInfo ci) {
        EmiStackPool.share(recipe);
    }

    @Inject(method = "bake", at = @At("HEAD"))
    private static void pipinha$dropPool(CallbackInfo ci) {
        EmiStackPool.finish();
    }
}
