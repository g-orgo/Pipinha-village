package com.pipinha.cinematictoms.mixin.ship;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Entity.class)
public interface EntityPositionAccessor {
    // Writes the field only: no section change, no move callback.
    @Accessor("position")
    void pipinha$setPosition(Vec3 position);

    @Accessor("blockPosition")
    void pipinha$setBlockPosition(BlockPos position);
}
