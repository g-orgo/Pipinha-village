package com.pipinha.lostcityfix.mixin;

import com.serilum.biomespawnpoint_common_neoforge.util.Util;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.dimension.LevelStem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

/**
 * Biome Spawn Point looks for the chosen spawn biome in every dimension and moves the spawn there when the overworld
 * does not have it (for example a Superflat world's single biome). The Lost City dimension uses the overworld biomes,
 * so it is not a valid spawn destination: a Superflat world must keep its spawn in the overworld.
 */
@Mixin(value = Util.class, remap = false)
public abstract class BiomeSpawnPointMixin {
    @Inject(method = "getDimensionKeysOverworldFirst", at = @At("RETURN"))
    private static void pipinha$skipLostCitySpawnDimension(
            CallbackInfoReturnable<List<ResourceKey<LevelStem>>> cir
    ) {
        cir.getReturnValue().removeIf(key ->
                key.location().getNamespace().equals("lostcities")
                        && key.location().getPath().equals("lostcity"));
    }
}
