package com.pipinha.skybound.parcool.mixin;

import com.alrex.parcool.api.action.SynchronizedProperty;
import com.alrex.parcool.common.action.impl.Grapple;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.pipinha.skybound.parcool.ContraptionFrame;
import com.pipinha.skybound.parcool.ContraptionParkour;
import com.pipinha.skybound.parcool.FrameHolder;
import com.pipinha.skybound.parcool.PlotAnchored;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/** A hook that lands on a contraption keeps its anchor in the plot, so the rope follows the contraption. */
@Mixin(Grapple.class)
public abstract class GrappleMixin implements PlotAnchored {
    @Shadow
    @Final
    private SynchronizedProperty<Vec3> propertyAnchor;

    @Override
    public Vec3 pipinha$getAnchorPoint() {
        return this.propertyAnchor.get();
    }

    @WrapMethod(method = "prepareThrow")
    private void pipinha$throwAtContraption(Player player, Operation<Void> original) {
        original.call(player);
        Vec3 anchor = this.propertyAnchor.get();
        SubLevel hit = anchor == null ? null : Sable.HELPER.getContaining(player.level(), anchor);
        ((FrameHolder) this).pipinha$setContraption(hit);
        if (hit != null) {
            // Aim again from the plot: distances to the hook only make sense in the same coordinates.
            try (ContraptionFrame frame = ContraptionFrame.open(player, hit)) {
                original.call(player);
            }
        }
    }

    @ModifyReturnValue(method = {"getAnchor", "getPivot", "getPreviewTarget"}, at = @At("RETURN"), require = 3)
    private Vec3 pipinha$pointToWorld(Vec3 point) {
        return ContraptionParkour.pointToWorld(point);
    }
}
