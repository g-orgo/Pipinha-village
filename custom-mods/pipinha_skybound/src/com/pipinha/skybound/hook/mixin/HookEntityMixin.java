package com.pipinha.skybound.hook.mixin;

import com.mojang.logging.LogUtils;
import com.oe.rehooked.entities.hook.HookEntity;
import com.pipinha.skybound.hook.ShipHook;
import com.pipinha.skybound.hook.ShipHooks;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.companion.math.JOMLConversion;
import dev.ryanhcode.sable.sublevel.SubLevel;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3d;
import org.joml.Vector3f;
import org.slf4j.Logger;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A hook on a contraption follows the block it holds. */
@Mixin(HookEntity.class)
public abstract class HookEntityMixin extends Projectile implements ShipHook {
    @Unique
    private static final Logger PIPINHA$LOGGER = LogUtils.getLogger();
    /** Held point relative to the held block: a float has no precision for whole plot coordinates. */
    @Unique
    private static final EntityDataAccessor<Vector3f> PIPINHA$GRIP =
            SynchedEntityData.defineId(HookEntity.class, EntityDataSerializers.VECTOR3);

    @Unique
    private Vec3 pipinha$localDirection;

    private HookEntityMixin(EntityType<? extends Projectile> type, Level level) {
        super(type, level);
    }

    @Shadow
    public abstract HookEntity.State getState();

    @Shadow
    public abstract void setState(HookEntity.State state);

    @Shadow
    public abstract void setReason(HookEntity.Reason reason);

    @Shadow
    public abstract Optional<BlockPos> getHitPos();

    @Shadow
    public abstract Vector3f getShotDirection();

    @Shadow
    public abstract void setShotDirection(Vector3f direction);

    // HEAD: ReHooked builds the data at the end of this method, and every accessor must be there by then.
    @Inject(method = "defineSynchedData", at = @At("HEAD"))
    private void pipinha$defineGrip(SynchedEntityData.Builder builder, CallbackInfo ci) {
        builder.define(PIPINHA$GRIP, new Vector3f(Float.NaN));
    }

    @Override
    public SubLevel pipinha$ship() {
        BlockPos held = this.getState() == HookEntity.State.PULLING ? this.getHitPos().orElse(null) : null;
        SubLevel ship = held == null ? null : Sable.HELPER.getContaining(this.level(), held);
        return ship == null || ship.isRemoved() ? null : ship;
    }

    @Override
    public Vec3 pipinha$grip() {
        Vector3f grip = this.entityData.get(PIPINHA$GRIP);
        return grip.isFinite() && this.pipinha$ship() != null
                ? Vec3.atLowerCornerOf(this.getHitPos().orElseThrow()).add(new Vec3(grip)) : null;
    }

    @Inject(method = "tickPulling", at = @At("HEAD"), cancellable = true)
    private void pipinha$letGoOfMissingShip(CallbackInfo ci) {
        BlockPos held = this.getHitPos().orElse(null);
        if (held == null || !ShipHooks.isOrphan(this.level(), held)) {
            return;
        }
        if (!this.level().isClientSide()) {
            this.setDeltaMovement(Vec3.ZERO);
            this.setReason(HookEntity.Reason.BREAK);
            this.setState(HookEntity.State.RETRACTING);
        }
        ci.cancel();
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void pipinha$followShip(CallbackInfo ci) {
        SubLevel ship = this.pipinha$ship();
        if (ship == null) {
            return;
        }
        boolean client = this.level().isClientSide();
        Vec3 grip = this.pipinha$grip();
        if (grip == null) {
            if (client) {
                return;
            }
            // The hook has just landed: it stopped in the world, a little before the block.
            grip = ship.logicalPose().transformPositionInverse(this.position());
            BlockPos held = this.getHitPos().orElseThrow();
            this.entityData.set(PIPINHA$GRIP, grip.subtract(Vec3.atLowerCornerOf(held)).toVector3f());
            PIPINHA$LOGGER.info("[shipHook] hook {} caught contraption {} at {} (block {})",
                    this.getId(), ship.getUniqueId(), this.position(), held);
        }
        this.setPos(ship.logicalPose().transformPosition(grip));
        if (client) {
            // The model points where it was shot, so it has to turn together with the contraption.
            if (this.pipinha$localDirection == null) {
                Vec3 shot = new Vec3(this.getShotDirection());
                this.pipinha$localDirection = JOMLConversion.toMojang(
                        ship.logicalPose().transformNormalInverse(JOMLConversion.toJOML(shot)));
            }
            Vector3d direction = ship.logicalPose().transformNormal(JOMLConversion.toJOML(this.pipinha$localDirection));
            this.setShotDirection(direction.get(new Vector3f()));
        }
    }
}
