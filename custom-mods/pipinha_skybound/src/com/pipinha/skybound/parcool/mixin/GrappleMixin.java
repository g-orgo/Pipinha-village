package com.pipinha.skybound.parcool.mixin;

import com.alrex.parcool.ParCool;
import com.alrex.parcool.api.action.ContinuableAction;
import com.alrex.parcool.api.action.SynchronizedProperty;
import com.alrex.parcool.common.action.impl.Grapple;
import com.alrex.parcool.common.grapple.GrappleTargeting;
import com.alrex.parcool.common.item.misc.GrapplingHookItem;
import com.alrex.parcool.config.ParCoolConfig;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.pipinha.skybound.hull.CreateDecks;
import com.pipinha.skybound.hull.Hull;
import com.pipinha.skybound.parcool.ContraptionFrame;
import com.pipinha.skybound.parcool.ContraptionParkour;
import com.pipinha.skybound.parcool.FrameHolder;
import com.pipinha.skybound.parcool.PlotAnchored;
import dev.ryanhcode.sable.Sable;
import net.minecraft.client.Minecraft;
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
    @Shadow
    private GrappleTargeting.Result pendingTarget;
    @Shadow
    private Vec3 previewTarget;

    @Shadow
    private static ParCoolConfig.Server.GrapplingHook config() {
        throw new AssertionError();
    }

    @Override
    public Vec3 pipinha$getAnchorPoint() {
        return this.propertyAnchor.get();
    }

    @WrapMethod(method = "prepareThrow")
    private void pipinha$throwAtContraption(Player player, Operation<Void> original) {
        original.call(player);
        Vec3 anchor = this.propertyAnchor.get();
        Hull hit = anchor == null ? null : ContraptionParkour.hullAt(player.level(), anchor);
        Vec3 eye = player.getEyePosition();
        double reach = anchor == null ? 0.0
                : Math.sqrt(Sable.HELPER.distanceSquaredWithSubLevels(player.level(), eye, anchor));
        CreateDecks.Pick nearer = CreateDecks.pick(player, eye, eye.add(player.getLookAngle().scale(reach)));
        if (nearer != null) {
            hit = nearer.hull();
        }
        if (hit != null) {
            // Aim again from the contraption: distances to the hook only make sense in the same coordinates.
            try (ContraptionFrame frame = ContraptionFrame.open(player, hit)) {
                original.call(player);
            }
            if (nearer != null && this.pendingTarget == null) {
                // Too close to it: the throw goes as if it was not there.
                original.call(player);
                hit = null;
            }
        }
        ((FrameHolder) this).pipinha$setContraption(hit);
    }

    /** The indicator of where the hook lands shows on Create contraptions too. Sable makes its own part of any ray. */
    @WrapMethod(method = "updatePreviewTarget")
    private void pipinha$previewOnContraption(Operation<Void> original) {
        original.call();
        Player player = Minecraft.getInstance().player;
        if (player == null || ((ContinuableAction) (Object) this).isDoing() || !GrapplingHookItem.isHeld(player)
                || !ParCool.getConfig().client().showTargetIndicator.get()
                || player.getAbilities().flying || player.isSpectator()) {
            return;
        }
        Vec3 eye = player.getEyePosition();
        CreateDecks.Pick pick = CreateDecks.pick(player, eye, eye.add(player.getLookAngle().scale(config().maxRange().get())));
        if (pick != null && pick.distance() >= 3.0 && (this.previewTarget == null
                || Sable.HELPER.distanceSquaredWithSubLevels(player.level(), eye, this.previewTarget) > pick.distance() * pick.distance())) {
            this.previewTarget = pick.hit().getLocation();
        }
    }

    @ModifyReturnValue(method = {"getAnchor", "getPivot", "getPreviewTarget"}, at = @At("RETURN"), require = 3)
    private Vec3 pipinha$pointToWorld(Vec3 point) {
        return ContraptionParkour.pointToWorld(point);
    }
}
