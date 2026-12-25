package com.pipinha.society.mixin.memory;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.logging.LogUtils;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import punchy.client.model.ResourcePackGeoRegistry;

// Punchy parsed every model of every mod and kept 787 thousand bones, but it only looks up the models named in
// its rp_geo_map.json files. The mappings are read first now, and only those models are parsed.
@Mixin(value = ResourcePackGeoRegistry.class, remap = false)
public abstract class ResourcePackGeoRegistryMixin {
    @Shadow
    private static void loadModelBones(ResourceManager manager) {
        throw new AssertionError();
    }

    @WrapOperation(method = "load", at = @At(value = "INVOKE",
        target = "Lpunchy/client/model/ResourcePackGeoRegistry;loadModelBones(Lnet/minecraft/server/packs/resources/ResourceManager;)V"))
    private static void pipinha$waitForMappings(ResourceManager manager, Operation<Void> original) {
    }

    @Inject(method = "load", at = @At("RETURN"))
    private static void pipinha$loadMappedBones(ResourceManager manager, CallbackInfo ci) {
        if (manager != null) {
            loadModelBones(manager);
        }
    }

    @WrapOperation(method = "loadModelBones", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/server/packs/resources/ResourceManager;listResources(Ljava/lang/String;Ljava/util/function/Predicate;)Ljava/util/Map;"))
    private static Map<ResourceLocation, Resource> pipinha$onlyMapped(ResourceManager manager, String path,
            Predicate<ResourceLocation> filter, Operation<Map<ResourceLocation, Resource>> original) {
        Set<ResourceLocation> mapped = Set.copyOf(ResourcePackGeoRegistry.getMappedModelIds());
        Map<ResourceLocation, Resource> models = original.call(manager, path, filter.and(mapped::contains));
        LogUtils.getLogger().info("[memFix] Punchy: {} mapped models read", models.size());
        return models;
    }
}
