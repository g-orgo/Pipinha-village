package com.pipinha.skybound.parcool.mixin;

import com.alrex.parcool.api.action.Action;
import com.alrex.parcool.common.action.impl.ClimbUp;
import com.alrex.parcool.common.action.impl.Grapple;
import com.alrex.parcool.common.action.impl.HangOn;
import com.alrex.parcool.common.action.impl.HideInBlock;
import com.alrex.parcool.common.action.impl.HorizontalWallRun;
import com.alrex.parcool.common.action.impl.PoleClimb;
import com.alrex.parcool.common.action.impl.RideZipline;
import com.alrex.parcool.common.action.impl.SlideDown;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.pipinha.skybound.parcool.ContraptionParkour;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Directions read by the animations. Each target class has exactly one of the listed methods. */
@Mixin({HangOn.class, ClimbUp.class, SlideDown.class, PoleClimb.class,
        HorizontalWallRun.class, HideInBlock.class, RideZipline.class, Grapple.class})
public abstract class WallVectorMixin {
    @ModifyReturnValue(
            method = {"getWallVec", "getRunningDirection", "getFacingVec", "getZiplineOffset", "getAcceleration"},
            at = @At("RETURN"))
    private Vec3 pipinha$directionToWorld(Vec3 direction) {
        return ContraptionParkour.directionToWorld((Action) (Object) this, direction);
    }
}
