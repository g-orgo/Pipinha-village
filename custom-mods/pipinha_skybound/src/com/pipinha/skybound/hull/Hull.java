package com.pipinha.skybound.hull;

import com.simibubi.create.content.contraptions.AbstractContraptionEntity;
import dev.ryanhcode.sable.companion.math.Pose3dc;
import dev.ryanhcode.sable.sublevel.SubLevel;
import javax.annotation.Nullable;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * A moving body made of blocks: a Sable contraption or a Create one (train, elevator, piston, bearing, cart...).
 * Its blocks have fixed local coordinates, far from any place of the world, and the pose takes them to the world.
 * Compare with equals: two hulls are the same when they stand for the same contraption.
 */
public interface Hull {
    @Nullable
    static Hull of(@Nullable SubLevel ship) {
        return ship == null ? null : new SableHull(ship);
    }

    @Nullable
    static Hull of(@Nullable AbstractContraptionEntity contraption) {
        return contraption == null ? null : new CreateHull(contraption);
    }

    boolean isRemoved();

    /** Where it is at the end of its last tick. */
    Pose3dc pose();

    /** Where it was one tick before that. */
    Pose3dc lastPose();

    /** Where it is drawn. Client only. */
    Pose3dc renderPose();

    /** The level that answers for its blocks at local coordinates. */
    Level blocks(Level level);

    /** For the log. */
    String name();

    /** How far a point of the world went with it in its last tick. */
    default Vec3 motionAt(Vec3 point) {
        return this.pose().transformPosition(this.lastPose().transformPositionInverse(point)).subtract(point);
    }
}
