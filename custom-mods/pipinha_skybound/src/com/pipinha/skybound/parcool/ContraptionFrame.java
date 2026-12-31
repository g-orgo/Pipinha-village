package com.pipinha.skybound.parcool;

import com.pipinha.skybound.hull.CreateHull;
import com.pipinha.skybound.hull.Hull;
import com.pipinha.skybound.hull.SableHull;
import com.pipinha.skybound.hull.mixin.EntityLevelAccessor;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.companion.math.JOMLConversion;
import dev.ryanhcode.sable.companion.math.Pose3dc;
import dev.ryanhcode.sable.mixinterface.entity.entity_sublevel_collision.EntityMovementExtension;
import dev.ryanhcode.sable.sublevel.SubLevel;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3d;

/**
 * While open, the client player is described in the local coordinates of a contraption (position, box,
 * rotation, motion and, on a Create one, the level), so ParCool's block checks, wall directions and block
 * snapping read the real blocks of the contraption. Closing it puts the player back and converts what the action changed.
 */
public final class ContraptionFrame implements AutoCloseable {
    // Thread local because the integrated server runs the same ParCool classes on its own thread.
    private static final ThreadLocal<ContraptionFrame> CURRENT = new ThreadLocal<>();
    private static final double CONTACT_MARGIN = 1.0E-3;
    private static final double MAX_CONTACT_MARGIN = 0.08;

    public final Hull hull;
    /** The real level: on a Create contraption the player has another one while the frame is open. */
    public final Level level;
    private final Player player;
    private final Pose3dc pose;
    private final float[] worldYaw;
    private final float[] localYaw;
    private final Vec3 worldPos;
    private final Vec3 worldOld;
    private final Vec3 worldMotion;
    private final AABB worldBox;
    private final Vec3 localPos;
    private final Vec3 localMotion;
    private final AABB localBox;

    private ContraptionFrame(Player player, Hull hull, Pose3dc pose, Pose3dc oldPose) {
        this.player = player;
        this.hull = hull;
        this.level = player.level();
        this.pose = pose;
        float yawOffset = (float) Math.toDegrees(yaw(pose));
        this.worldYaw = readYaw();
        this.localYaw = this.worldYaw.clone();
        for (int i = 0; i < this.localYaw.length; i++) {
            this.localYaw[i] += yawOffset;
        }
        this.worldPos = player.position();
        this.worldOld = new Vec3(player.xo, player.yo, player.zo);
        this.worldMotion = player.getDeltaMovement();
        this.worldBox = player.getBoundingBox();

        // The body stays upright in the world, so it is mapped by its center, not by the feet.
        double half = this.worldBox.getYsize() / 2.0;
        this.localPos = pose.transformPositionInverse(this.worldPos.add(0.0, half, 0.0)).subtract(0.0, half, 0.0);
        this.localMotion = toLocalVector(pose, this.worldMotion);
        Vec3 localOld = oldPose.transformPositionInverse(this.worldOld.add(0.0, half, 0.0)).subtract(0.0, half, 0.0);

        // Plot coordinates are in the tens of millions and the deck may lean: without a margin the
        // surface being touched would count as an overlap in every direction.
        double lean = Math.sqrt(Math.max(0.0, 1.0 - Math.pow(upDot(pose), 2.0)));
        double margin = Math.min(MAX_CONTACT_MARGIN, CONTACT_MARGIN + lean * half);
        double halfWidth = this.worldBox.getXsize() / 2.0;
        this.localBox = new AABB(
                this.localPos.x - halfWidth, this.localPos.y, this.localPos.z - halfWidth,
                this.localPos.x + halfWidth, this.localPos.y + half * 2.0, this.localPos.z + halfWidth).deflate(margin);

        ((EntityMovementExtension) player).sable$setPosField(this.localPos);
        player.setBoundingBox(this.localBox);
        player.setDeltaMovement(this.localMotion);
        setOld(localOld);
        writeYaw(this.localYaw);
        setLevel(hull.blocks(this.level));
        CURRENT.set(this);
    }

    /** Opens the frame for a tick that already ended: the player and the current pose match. */
    @Nullable
    public static ContraptionFrame open(Player player, @Nullable Hull hull) {
        if (hull == null || CURRENT.get() != null) {
            return null;
        }
        return new ContraptionFrame(player, hull, hull.pose(), hull.lastPose());
    }

    @Nullable
    public static ContraptionFrame current() {
        return CURRENT.get();
    }

    @Override
    public void close() {
        CURRENT.remove();
        setLevel(this.level);
        Vec3 endPos = this.player.position();
        Vec3 endMotion = this.player.getDeltaMovement();
        boolean boxChanged = this.player.getBoundingBox() != this.localBox;
        ((EntityMovementExtension) this.player).sable$setPosField(this.worldPos);
        this.player.setBoundingBox(this.worldBox);
        setOld(this.worldOld);
        // Same value back when untouched, so opening frames every tick never drifts the camera.
        float[] endYaw = readYaw();
        for (int i = 0; i < endYaw.length; i++) {
            endYaw[i] = this.worldYaw[i] + (endYaw[i] - this.localYaw[i]);
        }
        writeYaw(endYaw);
        this.player.setDeltaMovement(
                endMotion.equals(this.localMotion) ? this.worldMotion : toWorldVector(this.pose, endMotion));
        if (boxChanged || !endPos.equals(this.localPos)) {
            this.player.setPos(toWorldPoint(endPos));
        }
    }

    private Vec3 toWorldPoint(Vec3 local) {
        return this.worldPos.add(toWorldVector(this.pose, local.subtract(this.localPos)));
    }

    private void setLevel(Level level) {
        if (this.player.level() != level) {
            ((EntityLevelAccessor) this.player).pipinha$setLevelField(level);
        }
    }

    private void setOld(Vec3 old) {
        this.player.xo = old.x;
        this.player.yo = old.y;
        this.player.zo = old.z;
    }

    private float[] readYaw() {
        return new float[] {
                this.player.getYRot(), this.player.yRotO, this.player.yHeadRot,
                this.player.yHeadRotO, this.player.yBodyRot, this.player.yBodyRotO};
    }

    private void writeYaw(float[] yaw) {
        this.player.setYRot(yaw[0]);
        this.player.yRotO = yaw[1];
        this.player.yHeadRot = yaw[2];
        this.player.yHeadRotO = yaw[3];
        this.player.yBodyRot = yaw[4];
        this.player.yBodyRotO = yaw[5];
    }

    /** Makes a target registered inside a frame follow the contraption when the player moves. */
    public static Supplier<Vec3> bind(Supplier<Vec3> supplier, boolean point) {
        ContraptionFrame origin = CURRENT.get();
        if (origin == null) {
            return supplier;
        }
        Player player = origin.player;
        Hull hull = origin.hull;
        return () -> {
            if (hull.isRemoved() || CURRENT.get() != null) {
                return null;
            }
            // Sable carries a tracked player from the last pose to the current one inside move().
            // Without physics that carry is skipped, and its last value must not be applied again.
            EntityMovementExtension movement = (EntityMovementExtension) player;
            if (player.noPhysics && movement.sable$getCollisionInfo() != null) {
                movement.sable$getCollisionInfo().inheritedMotion = null;
            }
            Pose3dc pose = poseBeforeCarry(hull, player.noPhysics ? null : Sable.HELPER.getTrackingSubLevel(player));
            try (ContraptionFrame frame = new ContraptionFrame(player, hull, pose, pose)) {
                Vec3 local = supplier.get();
                if (local == null) {
                    return null;
                }
                return point ? frame.toWorldPoint(local) : toWorldVector(pose, local);
            }
        };
    }

    /** The pose to aim with when Sable will still add the movement of the contraption it tracks. */
    private static Pose3dc poseBeforeCarry(Hull hull, @Nullable SubLevel tracked) {
        if (tracked != null && hull instanceof SableHull sable && sable.ship() == tracked) {
            return hull.lastPose();
        }
        if (tracked != null && hull instanceof CreateHull create && create.ship() == tracked) {
            return create.poseBeforeShip();
        }
        return hull.pose();
    }

    static double upDot(Pose3dc pose) {
        return pose.orientation().transform(new Vector3d(0.0, 1.0, 0.0)).y;
    }

    /** Angle to give to Vec3.yRot to turn a horizontal plot vector into a world one. */
    static double yaw(Pose3dc pose) {
        Vector3d south = pose.orientation().transform(new Vector3d(0.0, 0.0, 1.0));
        return Math.atan2(south.x, south.z);
    }

    private static Vec3 toWorldVector(Pose3dc pose, Vec3 local) {
        return JOMLConversion.toMojang(pose.transformNormal(JOMLConversion.toJOML(local)));
    }

    private static Vec3 toLocalVector(Pose3dc pose, Vec3 world) {
        return JOMLConversion.toMojang(pose.transformNormalInverse(JOMLConversion.toJOML(world)));
    }
}
