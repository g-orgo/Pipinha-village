package com.pipinha.skybound.parcool.mixin;

import com.alrex.parcool.common.action.AdditionalProperties;
import com.alrex.parcool.common.action.InteractingWallDirection;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.pipinha.skybound.parcool.ContraptionFrame;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/** The wall found from a contraption must not share the per tick cache of the wall found in the world. */
@Mixin(AdditionalProperties.class)
public abstract class AdditionalPropertiesMixin {
    @Shadow
    @Final
    private Player player;

    @WrapMethod(method = "getDefaultWallInteraction")
    private InteractingWallDirection pipinha$wallOnContraption(Operation<InteractingWallDirection> original) {
        return ContraptionFrame.current() != null ? InteractingWallDirection.getAdjacentWall(this.player) : original.call();
    }
}
