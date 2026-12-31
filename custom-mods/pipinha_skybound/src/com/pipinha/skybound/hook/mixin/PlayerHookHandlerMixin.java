package com.pipinha.skybound.hook.mixin;

import com.oe.rehooked.entities.hook.HookEntity;
import com.oe.rehooked.handlers.hook.client.CPlayerHookHandler;
import com.oe.rehooked.handlers.hook.def.ICommonPlayerHookHandler;
import com.oe.rehooked.handlers.hook.server.SPlayerHookHandler;
import com.oe.rehooked.utils.PositionHelper;
import com.oe.rehooked.utils.VectorHelper;
import com.pipinha.skybound.hook.CreateHit;
import com.pipinha.skybound.hook.CreateRide;
import com.pipinha.skybound.hook.HookMove;
import com.pipinha.skybound.hook.HookPullBias;
import com.pipinha.skybound.hook.ShipHook;
import com.pipinha.skybound.hook.ShipHooks;
import java.util.List;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({CPlayerHookHandler.class, SPlayerHookHandler.class})
public abstract class PlayerHookHandlerMixin implements ICommonPlayerHookHandler, HookPullBias {
    @Unique
    private Vec3 pipinha$pullBias = Vec3.ZERO;
    @Unique
    private CreateRide pipinha$ride;

    @Override
    public Vec3 pipinha$pullBias() {
        return this.pipinha$pullBias;
    }

    @Override
    public void pipinha$setPullBias(Vec3 bias) {
        this.pipinha$pullBias = bias == null ? Vec3.ZERO : bias;
    }

    /** ReHooked pulls toward the midpoint; W/S shift that point toward or away from an aimed hook. */
    @Override
    public Vec3 getPullCenter() {
        List<HookEntity> pulling = HookMove.pulling(this.getHooks());
        if (pulling.size() < 2) {
            this.pipinha$pullBias = Vec3.ZERO;
            return HookMove.baseCenter(pulling);
        }
        return HookMove.target(HookMove.baseCenter(pulling), this.pipinha$pullBias, pulling);
    }

    @Inject(
            method = {
                    "addHook(Lcom/oe/rehooked/entities/hook/HookEntity;)V",
                    "addHook(I)V",
                    "removeHook(Lcom/oe/rehooked/entities/hook/HookEntity;)V",
                    "removeHook(I)V",
                    "removeAllHooks()V"
            },
            at = @At("HEAD"))
    private void pipinha$resetPullBias(CallbackInfo ci) {
        this.pipinha$pullBias = Vec3.ZERO;
    }

    /** Before the pull is worked out, so that it starts from where the contraption has just left the player. */
    @Inject(method = "update", at = @At("HEAD"))
    private void pipinha$rideContraption(CallbackInfo ci) {
        Player player = this.getOwner().orElse(null);
        if (player == null) {
            this.pipinha$ride = null;
            return;
        }
        for (HookEntity hook : this.getHooks()) {
            // Pistons and bearings move after the entities, so the hook is a step behind.
            if (((ShipHook) hook).pipinha$contraption() != null) {
                ((ShipHook) hook).pipinha$follow();
            }
        }
        this.pipinha$ride = CreateRide.next(player, this.getHooks(), this.pipinha$ride);
    }

    /** Same rule as ReHooked, which looks for the block in the level and finds air where a Create one is. */
    @Override
    public Vec3 reduceCollisions(double x, double y, double z) {
        Player player = this.getOwner().orElse(null);
        return player == null ? null : new Vec3(
                pipinha$reduce(player, new Vec3(1.0, 0.0, 0.0), x, 1.0),
                pipinha$reduce(player, new Vec3(0.0, 1.0, 0.0), y, 1.5),
                pipinha$reduce(player, new Vec3(0.0, 0.0, 1.0), z, 1.0));
    }

    @Unique
    private static double pipinha$reduce(Player player, Vec3 axis, double amount, double margin) {
        BlockHitResult hit = VectorHelper.getFromEntityAndAngle(player, axis, amount, PositionHelper::getWaistPosition);
        if (hit.getType() != HitResult.Type.BLOCK
                || !(hit instanceof CreateHit) && player.level().getBlockState(hit.getBlockPos()).isAir()) {
            return amount;
        }
        double free = hit.getLocation().distanceTo(PositionHelper.getWaistPosition(player));
        return free <= margin ? 0.0 : free * Math.signum(amount);
    }

    @Inject(method = "update", at = @At("TAIL"))
    private void pipinha$carryHooked(CallbackInfo ci) {
        if (this.countPulling() < 2) {
            this.pipinha$pullBias = Vec3.ZERO;
        }
        Player player = this.getOwner().orElse(null);
        if (player != null) {
            ShipHooks.carry(player, this.getHooks());
        }
    }

    /** Overrides the default of the interface: the jump off the rope must not count the contraption twice. */
    @Override
    public Vec3 actualPlayerPositionChange() {
        Player player = this.getOwner().orElse(null);
        Vec3 last = this.getLastPlayerPosition().orElse(null);
        if (player == null || last == null) {
            return Vec3.ZERO;
        }
        Vec3 change = player.position().subtract(last).subtract(ShipHooks.carriedMotion(player, this.getHooks()));
        // Create does not keep its motion after a jump as Sable does, so the jump, on the client, takes it along.
        return this.pipinha$ride != null && !player.level().isClientSide()
                ? change.subtract(this.pipinha$ride.moved()) : change;
    }
}
