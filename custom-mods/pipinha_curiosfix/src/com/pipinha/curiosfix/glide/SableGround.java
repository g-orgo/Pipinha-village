package com.pipinha.curiosfix.glide;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.companion.math.BoundingBox3d;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Sable contraption blocks count as solid ground for the paraglider slot check. */
final class SableGround {

    private SableGround() {
    }

    /** The box as an entity mounted on a contraption sees it: in the plot, or the same one when it is on none. */
    static AABB toParent(Entity mounted, AABB area) {
        SubLevel ship = Sable.HELPER.getContaining(mounted);
        return ship == null || ship.isRemoved() ? area
                : CreateGround.around(area, ship.logicalPose()::transformPositionInverse);
    }

    /** True when any contraption block collides with the world-space box around the player. */
    static boolean hasCollision(Player player, AABB area) {
        BoundingBox3d worldBox = new BoundingBox3d(area);
        for (SubLevel subLevel : Sable.HELPER.getAllIntersecting(player.level(), worldBox)) {
            if (subLevel.isRemoved()) {
                continue;
            }
            BoundingBox3d local = new BoundingBox3d(worldBox).transformInverse(subLevel.logicalPose());
            AABB localBox = new AABB(local.minX, local.minY, local.minZ,
                    local.maxX, local.maxY, local.maxZ);
            for (VoxelShape shape : player.level().getBlockCollisions(null, localBox)) {
                if (!shape.isEmpty()) {
                    return true;
                }
            }
        }
        return false;
    }
}
