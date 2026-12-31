package com.pipinha.deerfix.mixin;

import com.mojang.logging.LogUtils;
import com.pipinha.deerfix.StairCells;
import com.pipinha.deerfix.StairRide;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.pathfinder.FlyNodeEvaluator;
import net.minecraft.world.level.pathfinder.NodeEvaluator;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.PathfindingContext;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import org.slf4j.Logger;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Every walking mob one block wide or more (lion, horse, bison...) finds its way up stairs. */
@Mixin(WalkNodeEvaluator.class)
public abstract class WalkNodeEvaluatorMixin extends NodeEvaluator {
    @Unique
    private static final Logger PIPINHA$LOGGER = LogUtils.getLogger();

    @Unique
    private static final Set<EntityType<?>> PIPINHA$LOGGED = ConcurrentHashMap.newKeySet();

    @Inject(method = "getPathTypeWithinMobBB", at = @At("RETURN"))
    private void pipinha$rideStairs(PathfindingContext context, int x, int y, int z, CallbackInfoReturnable<Set<PathType>> cir) {
        if (this.entityWidth <= 1 || (Object) this instanceof FlyNodeEvaluator) {
            return;
        }
        Set<PathType> types = cir.getReturnValue();
        if (!types.contains(PathType.BLOCKED)) {
            return;
        }
        StairCells cells = new StairCells(this, context, this.mob, x, y, z);
        if (!StairRide.fits(this.entityWidth, this.entityHeight, this.entityDepth, cells)) {
            return;
        }
        types.remove(PathType.BLOCKED);
        if (PIPINHA$LOGGED.add(this.mob.getType())) {
            PIPINHA$LOGGER.info("[StairRide] {} (width {}) can path up stairs, first at {} {} {}",
                EntityType.getKey(this.mob.getType()), this.mob.getBbWidth(), x, y, z);
        }
    }
}
