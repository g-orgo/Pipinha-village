package com.pipinha.skybound.hook;

import com.oe.rehooked.entities.hook.HookEntity;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.companion.math.Pose3d;
import dev.ryanhcode.sable.mixinterface.entity.entity_sublevel_collision.EntityMovementExtension;
import dev.ryanhcode.sable.sublevel.SubLevel;
import java.util.Collection;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * ReHooked hooks on Sable contraptions. The hook entity always lives in world coordinates; only the
 * block it holds (and the grip on that block) is kept in the plot of the contraption, some 20 million
 * blocks away. Mixing both made the hook fly to the plot, generating chunks until the memory ran out.
 */
public final class ShipHooks {
    private ShipHooks() {
    }

    /** Sable answers a ray that hits a contraption in plot coordinates. The block stays there, the point does not. */
    public static BlockHitResult toWorld(Level level, BlockHitResult hit) {
        if (hit.getType() != HitResult.Type.BLOCK) {
            return hit;
        }
        SubLevel ship = Sable.HELPER.getContaining(level, hit.getBlockPos());
        if (ship == null || !hit.getLocation().closerThan(Vec3.atCenterOf(hit.getBlockPos()), 4.0)) {
            return hit;
        }
        Vec3 point = ship.logicalPose().transformPosition(hit.getLocation());
        return new BlockHitResult(point, hit.getDirection(), hit.getBlockPos(), hit.isInside());
    }

    /** The block is in the plot area, but its contraption is gone or not loaded: never read a block there. */
    public static boolean isOrphan(Level level, BlockPos pos) {
        return Sable.HELPER.isInPlotGrid(level, pos.getX() >> 4, pos.getZ() >> 4)
                && Sable.HELPER.getContaining(level, pos) == null;
    }

    /** The contraption that holds every pulling hook, or null when there is none or they are split. */
    @Nullable
    public static SubLevel commonShip(Collection<HookEntity> hooks) {
        SubLevel common = null;
        for (HookEntity hook : hooks) {
            if (hook.getState() != HookEntity.State.PULLING) {
                continue;
            }
            SubLevel ship = ((ShipHook) hook).pipinha$ship();
            if (ship == null || common != null && common != ship) {
                return null;
            }
            common = ship;
        }
        return common;
    }

    /** Sable carries a tracked player along with the contraption, so the rope only has to reel in. */
    public static void carry(Player player, Collection<HookEntity> hooks) {
        SubLevel ship = commonShip(hooks);
        if (ship != null && player.isLocalPlayer() && !player.isPassenger()
                && Sable.HELPER.getTrackingSubLevel(player) != ship) {
            ((EntityMovementExtension) player).sable$setTrackingSubLevel(ship);
        }
    }

    /** What the contraption moved the player in the last tick. Sable already keeps it after a jump. */
    public static Vec3 carriedMotion(Player player, Collection<HookEntity> hooks) {
        SubLevel ship = commonShip(hooks);
        if (ship == null || Sable.HELPER.getTrackingSubLevel(player) != ship) {
            return Vec3.ZERO;
        }
        Pose3d last = new Pose3d(ship.lastPose());
        if (last.rotationPoint().lengthSquared() <= 0.0) {
            last.rotationPoint().set(ship.logicalPose().rotationPoint());
        }
        Vec3 position = player.position();
        return ship.logicalPose().transformPosition(last.transformPositionInverse(position)).subtract(position);
    }
}
