package com.pipinha.skybound.hull.mixin;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Only for the moments an entity is described in the coordinates of a Create contraption: the field, no side effects. */
@Mixin(Entity.class)
public interface EntityLevelAccessor {
    @Accessor("level")
    void pipinha$setLevelField(Level level);
}
