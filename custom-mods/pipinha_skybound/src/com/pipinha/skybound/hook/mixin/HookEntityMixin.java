package com.pipinha.skybound.hook.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.logging.LogUtils;
import com.oe.rehooked.entities.hook.HookEntity;
import com.oe.rehooked.utils.HandlerHelper;
import com.pipinha.skybound.hook.CreateHit;
import com.pipinha.skybound.hook.CreateHooks;
import com.pipinha.skybound.hook.HookReplace;
import com.pipinha.skybound.hook.ShipHook;
import com.pipinha.skybound.hook.ShipHooks;
import com.simibubi.create.content.contraptions.AbstractContraptionEntity;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.companion.math.JOMLConversion;
import dev.ryanhcode.sable.sublevel.SubLevel;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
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
public abstract class HookEntityMixin extends Projectile implements ShipHook, HookReplace {
    @Unique
    private static final Logger PIPINHA$LOGGER = LogUtils.getLogger();
    @Unique
    private boolean pipinha$replaceOnCatch;
    /** Held point relative to the held block: a float has no precision for whole plot coordinates. */
    @Unique
    private static final EntityDataAccessor<Vector3f> PIPINHA$GRIP =
            SynchedEntityData.defineId(HookEntity.class, EntityDataSerializers.VECTOR3);

    @Unique
    private static final int PIPINHA$NONE = -1;
    /** Entity id of the Create contraption that has the held block, or PIPINHA$NONE. */
    @Unique
    private static final EntityDataAccessor<Integer> PIPINHA$CONTRAPTION =
            SynchedEntityData.defineId(HookEntity.class, EntityDataSerializers.INT);
    /** The held block in that contraption. The hit position of ReHooked is only where it was in the world. */
    @Unique
    private static final EntityDataAccessor<BlockPos> PIPINHA$CONTRAPTION_BLOCK =
            SynchedEntityData.defineId(HookEntity.class, EntityDataSerializers.BLOCK_POS);

    @Unique
    private Vec3 pipinha$localDirection;
    /** The Create contraption the direction above was measured in. */
    @Unique
    private int pipinha$directionHolder = PIPINHA$NONE;
    @Unique
    private CreateHit pipinha$createHit;
    /** Still there after the contraption is taken apart, to find where the held block ended up. */
    @Unique
    private AbstractContraptionEntity pipinha$lastContraption;

    @Shadow
    protected boolean firstTickInState;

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
    protected abstract void setHitPos(BlockPos hitPos);

    @Shadow
    public abstract Vector3f getShotDirection();

    @Shadow
    public abstract void setShotDirection(Vector3f direction);

    @Shadow
    public abstract Player tryGetOwnerFromCachedId();

    @Override
    public void pipinha$setReplaceOnCatch(boolean replace) {
        this.pipinha$replaceOnCatch = replace;
    }

    @Override
    public boolean pipinha$replacesOnCatch() {
        return this.pipinha$replaceOnCatch;
    }

    // TAIL: the hook has already stored its block and state, so the old pull is no longer needed this tick.
    @Inject(method = "tickShot", at = @At("TAIL"))
    private void pipinha$replaceOldHooksOnCatch(CallbackInfo ci) {
        if (this.level().isClientSide() || !this.pipinha$replaceOnCatch
                || this.getState() != HookEntity.State.PULLING) {
            return;
        }
        this.pipinha$replaceOnCatch = false;
        Player owner = this.tryGetOwnerFromCachedId();
        if (owner == null) {
            return;
        }
        HandlerHelper.getHookHandler(owner).ifPresent(handler -> {
            List<HookEntity> all = new ArrayList<>(handler.getHooks());
            int ownIndex = all.indexOf(this);
            if (ownIndex <= 0) {
                return;
            }
            List<HookEntity> older = new ArrayList<>(all.subList(0, ownIndex));
            for (HookEntity hook : older) {
                handler.removeHook(hook);
            }
            PIPINHA$LOGGER.info("[hookSwap] shot #{} caught, released {} older hook(s)", this.getId(), older.size());
        });
    }

    // HEAD: ReHooked builds the data at the end of this method, and every accessor must be there by then.
    @Inject(method = "defineSynchedData", at = @At("HEAD"))
    private void pipinha$defineGrip(SynchedEntityData.Builder builder, CallbackInfo ci) {
        builder.define(PIPINHA$GRIP, new Vector3f(Float.NaN));
        builder.define(PIPINHA$CONTRAPTION, PIPINHA$NONE);
        builder.define(PIPINHA$CONTRAPTION_BLOCK, BlockPos.ZERO);
    }

    @Unique
    private boolean pipinha$isOnCreate() {
        return this.entityData.get(PIPINHA$CONTRAPTION) != PIPINHA$NONE;
    }

    @Override
    public AbstractContraptionEntity pipinha$contraption() {
        return this.pipinha$isOnCreate() && this.getState() == HookEntity.State.PULLING
                && this.level().getEntity(this.entityData.get(PIPINHA$CONTRAPTION)) instanceof AbstractContraptionEntity entity
                && entity.isAlive() && entity.getContraption() != null ? entity : null;
    }

    @Override
    public SubLevel pipinha$ship() {
        if (this.pipinha$isOnCreate()) {
            AbstractContraptionEntity contraption = this.pipinha$contraption();
            return contraption == null ? null : CreateHooks.shipOf(contraption);
        }
        BlockPos held = this.getState() == HookEntity.State.PULLING ? this.getHitPos().orElse(null) : null;
        SubLevel ship = held == null ? null : Sable.HELPER.getContaining(this.level(), held);
        return ship == null || ship.isRemoved() ? null : ship;
    }

    @Override
    public Vec3 pipinha$grip() {
        Vector3f grip = this.entityData.get(PIPINHA$GRIP);
        if (!grip.isFinite() || this.pipinha$contraption() == null
                && (this.pipinha$isOnCreate() || this.pipinha$ship() == null)) {
            return null;
        }
        return Vec3.atLowerCornerOf(this.pipinha$heldBlock()).add(new Vec3(grip));
    }

    /** In the Create contraption or, without one, in the level. */
    @Unique
    private BlockPos pipinha$heldBlock() {
        return this.pipinha$isOnCreate() ? this.entityData.get(PIPINHA$CONTRAPTION_BLOCK) : this.getHitPos().orElseThrow();
    }

    // The ray is kept because the block it answers with is only found in the contraption.
    @WrapOperation(method = "tickShot", at = @At(value = "INVOKE", target = "Lcom/oe/rehooked/utils/VectorHelper;"
            + "getFromEntityAndAngle(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/Vec3;D)Lnet/minecraft/world/phys/BlockHitResult;"))
    private BlockHitResult pipinha$keepCreateHit(Entity hook, Vec3 angle, double range, Operation<BlockHitResult> original) {
        BlockHitResult hit = original.call(hook, angle, range);
        this.pipinha$createHit = hit instanceof CreateHit create ? create : null;
        return hit;
    }

    @WrapOperation(method = "tickShot", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;"
            + "getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;"))
    private BlockState pipinha$hitCreateBlock(Level level, BlockPos pos, Operation<BlockState> original) {
        CreateHit hit = this.pipinha$createHit;
        return hit == null ? original.call(level, pos) : CreateHooks.stateAt(hit.contraption(), hit.localPos());
    }

    @Inject(method = "tickShot", at = @At(value = "INVOKE",
            target = "Lcom/oe/rehooked/entities/hook/HookEntity;setHitPos(Lnet/minecraft/core/BlockPos;)V"))
    private void pipinha$catchCreate(CallbackInfo ci) {
        CreateHit hit = this.pipinha$createHit;
        if (hit == null) {
            return;
        }
        this.pipinha$createHit = null;
        this.entityData.set(PIPINHA$CONTRAPTION, hit.contraption().getId());
        this.entityData.set(PIPINHA$CONTRAPTION_BLOCK, hit.localPos());
        PIPINHA$LOGGER.info("[createHook] hook {} caught contraption {} ({}) at {} (block {})", this.getId(),
                hit.contraption().getId(), hit.contraption().getContraption().getClass().getSimpleName(),
                hit.getLocation(), hit.localPos());
    }

    @WrapOperation(method = "lambda$handleSounds$1", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;"
            + "getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;"))
    private BlockState pipinha$soundOfCreateBlock(Level level, BlockPos pos, Operation<BlockState> original) {
        AbstractContraptionEntity contraption = this.pipinha$contraption();
        return contraption == null ? original.call(level, pos)
                : CreateHooks.stateAt(contraption, this.entityData.get(PIPINHA$CONTRAPTION_BLOCK));
    }

    @Unique
    private void pipinha$letGo() {
        this.setDeltaMovement(Vec3.ZERO);
        this.setReason(HookEntity.Reason.BREAK);
        this.setState(HookEntity.State.RETRACTING);
    }

    @Inject(method = "tickPulling", at = @At("HEAD"), cancellable = true)
    private void pipinha$checkHeldBlock(CallbackInfo ci) {
        BlockPos held = this.getHitPos().orElse(null);
        if (held == null) {
            return;
        }
        boolean client = this.level().isClientSide();
        if (this.pipinha$isOnCreate()) {
            ci.cancel();
            AbstractContraptionEntity contraption = this.pipinha$contraption();
            if (contraption != null
                    && !CreateHooks.stateAt(contraption, this.entityData.get(PIPINHA$CONTRAPTION_BLOCK)).isAir()) {
                if (this.firstTickInState) {
                    this.setDeltaMovement(Vec3.ZERO);
                }
            } else if (!client && !this.pipinha$landWithBlock()) {
                PIPINHA$LOGGER.info("[createHook] hook {} let go: {}", this.getId(),
                        contraption == null ? "contraption gone" : "block gone");
                this.pipinha$letGo();
            }
        } else if (ShipHooks.isOrphan(this.level(), held)) {
            if (!client) {
                this.pipinha$letGo();
            }
            ci.cancel();
        } else if (this.level().getBlockState(held).isAir() && (client || this.pipinha$boardWithBlock(held))) {
            // The client waits for the server to say whether the block broke or a contraption took it.
            ci.cancel();
        }
    }

    /** Pistons, elevators and bearings turn blocks into a contraption as they start: the hook goes along. */
    @Unique
    private boolean pipinha$boardWithBlock(BlockPos held) {
        AbstractContraptionEntity contraption = CreateHooks.assembledFrom(this.level(), held);
        if (contraption == null) {
            return false;
        }
        SubLevel ship = CreateHooks.shipOf(contraption);
        Vec3 parent = ship == null ? this.position() : ship.logicalPose().transformPositionInverse(this.position());
        Vec3 grip = this.pipinha$grip();
        BlockPos block = held.subtract(contraption.getContraption().anchor);
        this.entityData.set(PIPINHA$GRIP, (grip == null ? parent : grip).subtract(Vec3.atLowerCornerOf(held)).toVector3f());
        this.entityData.set(PIPINHA$CONTRAPTION, contraption.getId());
        this.entityData.set(PIPINHA$CONTRAPTION_BLOCK, block);
        PIPINHA$LOGGER.info("[createHook] hook {} went with the block {} into contraption {} ({})", this.getId(), held,
                contraption.getId(), contraption.getContraption().getClass().getSimpleName());
        return true;
    }

    /** The way back: the contraption was taken apart and its block is in the level again. */
    @Unique
    private boolean pipinha$landWithBlock() {
        AbstractContraptionEntity last = this.pipinha$lastContraption;
        Vector3f grip = this.entityData.get(PIPINHA$GRIP);
        if (last == null || last.isAlive() || !grip.isFinite()) {
            return false;
        }
        BlockPos block = this.entityData.get(PIPINHA$CONTRAPTION_BLOCK);
        BlockPos landed = BlockPos.containing(last.toGlobalVector(Vec3.atCenterOf(block), 1.0F));
        if (ShipHooks.isOrphan(this.level(), landed) || !this.level().isLoaded(landed)
                || !this.level().getBlockState(landed).is(CreateHooks.stateAt(last, block).getBlock())) {
            return false;
        }
        Vec3 point = Vec3.atLowerCornerOf(block).add(new Vec3(grip));
        this.setPos(CreateHooks.toWorld(last, CreateHooks.shipOf(last), point));
        this.pipinha$lastContraption = null;
        this.entityData.set(PIPINHA$CONTRAPTION, PIPINHA$NONE);
        // Worked out again if the block is on a Sable contraption.
        this.entityData.set(PIPINHA$GRIP, new Vector3f(Float.NaN));
        this.setHitPos(landed);
        PIPINHA$LOGGER.info("[createHook] hook {} stayed on the block {} left by contraption {}", this.getId(), landed,
                last.getId());
        return true;
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void pipinha$followContraption(CallbackInfo ci) {
        this.pipinha$follow();
    }

    @Override
    public void pipinha$follow() {
        AbstractContraptionEntity contraption = this.pipinha$contraption();
        SubLevel ship = this.pipinha$ship();
        if (contraption == null && ship == null) {
            return;
        }
        boolean client = this.level().isClientSide();
        Vec3 grip = this.pipinha$grip();
        if (grip == null) {
            if (client) {
                return;
            }
            // The hook has just landed: it stopped in the world, a little before the block.
            grip = ship == null ? this.position() : ship.logicalPose().transformPositionInverse(this.position());
            if (contraption != null) {
                grip = contraption.toLocalVector(grip, 1.0F);
            }
            BlockPos held = this.pipinha$heldBlock();
            this.entityData.set(PIPINHA$GRIP, grip.subtract(Vec3.atLowerCornerOf(held)).toVector3f());
            if (contraption == null) {
                PIPINHA$LOGGER.info("[shipHook] hook {} caught contraption {} at {} (block {})",
                        this.getId(), ship.getUniqueId(), this.position(), held);
            }
        }
        this.pipinha$lastContraption = contraption;
        this.setPos(CreateHooks.toWorld(contraption, ship, grip));
        if (client) {
            // The model points where it was shot, so it has to turn together with the contraption.
            int holder = this.entityData.get(PIPINHA$CONTRAPTION);
            if (this.pipinha$localDirection == null || this.pipinha$directionHolder != holder) {
                Vec3 shot = new Vec3(this.getShotDirection());
                if (ship != null) {
                    shot = JOMLConversion.toMojang(ship.logicalPose().transformNormalInverse(JOMLConversion.toJOML(shot)));
                }
                this.pipinha$localDirection = contraption == null ? shot : contraption.reverseRotation(shot, 1.0F);
                this.pipinha$directionHolder = holder;
            }
            Vec3 direction = contraption == null ? this.pipinha$localDirection
                    : contraption.applyRotation(this.pipinha$localDirection, 1.0F);
            if (ship != null) {
                direction = JOMLConversion.toMojang(ship.logicalPose().transformNormal(JOMLConversion.toJOML(direction)));
            }
            this.setShotDirection(direction.toVector3f());
        }
    }
}
