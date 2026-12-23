package com.pipinha.lostcityfix.mixin;

import com.yungnickyoung.minecraft.bettercaves.worldgen.BetterCavesWorldCarver;
import com.yungnickyoung.minecraft.bettercaves.worldgen.BetterCavesWorldCarverConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.chunk.CarvingMask;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Aquifer;
import net.minecraft.world.level.levelgen.carver.CarvingContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.function.Function;

/**
 * The pack's Better Caves config carves down to y=-63, which fits the overworld (min_y=-64) but not the Lost City
 * dimension (min_y=0). Lost City uses the overworld multi-noise biomes, so the overworld biome modifier also adds
 * Better Caves there and CarvingMask.set throws for y<0. Skip the carver in dimensions whose floor is above -63.
 */
@Mixin(value = BetterCavesWorldCarver.class, remap = false)
public abstract class BetterCavesWorldCarverMixin {
    @Inject(
            method = "carve(Lnet/minecraft/world/level/levelgen/carver/CarvingContext;Lcom/yungnickyoung/minecraft/bettercaves/worldgen/BetterCavesWorldCarverConfig;Lnet/minecraft/world/level/chunk/ChunkAccess;Ljava/util/function/Function;Lnet/minecraft/util/RandomSource;Lnet/minecraft/world/level/levelgen/Aquifer;Lnet/minecraft/world/level/ChunkPos;Lnet/minecraft/world/level/chunk/CarvingMask;)Z",
            at = @At("HEAD"), cancellable = true)
    private void pipinha$skipShallowDimensions(
            CarvingContext context,
            BetterCavesWorldCarverConfig config,
            ChunkAccess chunk,
            Function<BlockPos, Holder<Biome>> biomeResolver,
            RandomSource random,
            Aquifer aquifer,
            ChunkPos chunkPos,
            CarvingMask mask,
            CallbackInfoReturnable<Boolean> cir
    ) {
        if (chunk.getMinBuildHeight() > -63) {
            cir.setReturnValue(false);
        }
    }
}
