package com.pipinha.society.mixin.memory;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.pipinha.society.memory.client.LazyFoodModels;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.function.BiConsumer;
import java.util.function.Function;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import software.bernie.geckolib.cache.GeckoLibCache;

@Mixin(value = GeckoLibCache.class, remap = false)
@SuppressWarnings({"unchecked", "rawtypes"})
public abstract class GeckoLibCacheMixin {
    @WrapMethod(method = "loadResources")
    private static CompletableFuture<Void> pipinha$foodOnDemand(Executor executor, ResourceManager manager, String path,
            Function loader, BiConsumer map, Operation<CompletableFuture<Void>> original) {
        LazyFoodModels<Object> lazy = path.equals("geo") ? LazyFoodModels.MODELS : LazyFoodModels.ANIMATIONS;
        return lazy.load(loader, map, (newLoader, newMap) -> original.call(executor, manager, path, newLoader, newMap));
    }

    @ModifyReturnValue(method = "getBakedModels", at = @At("RETURN"))
    private static Map pipinha$foodModels(Map models) {
        return LazyFoodModels.MODELS.over((Map<ResourceLocation, Object>) models);
    }

    @ModifyReturnValue(method = "getBakedAnimations", at = @At("RETURN"))
    private static Map pipinha$foodAnimations(Map animations) {
        return LazyFoodModels.ANIMATIONS.over((Map<ResourceLocation, Object>) animations);
    }
}
