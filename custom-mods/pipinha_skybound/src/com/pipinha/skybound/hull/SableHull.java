package com.pipinha.skybound.hull;

import dev.ryanhcode.sable.companion.math.Pose3d;
import dev.ryanhcode.sable.companion.math.Pose3dc;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.world.level.Level;

/** A Sable contraption. Its blocks are in the level itself, in the plot. */
public record SableHull(SubLevel ship) implements Hull {
    @Override
    public boolean isRemoved() {
        return this.ship.isRemoved();
    }

    @Override
    public Pose3dc pose() {
        return new Pose3d(this.ship.logicalPose());
    }

    @Override
    public Pose3dc lastPose() {
        Pose3d last = new Pose3d(this.ship.lastPose());
        if (last.rotationPoint().lengthSquared() <= 0.0) {
            last.rotationPoint().set(this.ship.logicalPose().rotationPoint());
        }
        return last;
    }

    @Override
    public Pose3dc renderPose() {
        return this.ship instanceof ClientSubLevel client ? client.renderPose() : this.pose();
    }

    @Override
    public Level blocks(Level level) {
        return level;
    }

    @Override
    public String name() {
        return "Sable " + this.ship.getUniqueId();
    }
}
