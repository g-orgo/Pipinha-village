package com.pipinha.skybound.hull;

import com.simibubi.create.content.contraptions.AbstractContraptionEntity;
import com.simibubi.create.content.contraptions.ContraptionHandler;
import dev.ryanhcode.sable.companion.math.Pose3dc;
import dev.ryanhcode.sable.sublevel.SubLevel;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.apache.commons.lang3.mutable.MutableInt;

/**
 * Who and what is on or near a Create contraption, on both sides: the counterpart of Sable.HELPER. Also called by the
 * KubeJS scripts (voidFall.js, autoClaimChunk.js, homeCommand.js).
 */
public final class CreateDecks {
    /** How far below the feet a block of the contraption still counts as the one stood on. */
    private static final double FLOOR = 0.6;

    private CreateDecks() {
    }

    /** Every contraption in the loaded part of the level. */
    public static List<AbstractContraptionEntity> loaded(Level level) {
        // The blocks of a contraption as a level have none of their own.
        if (level instanceof HullLevel) {
            return List.of();
        }
        Map<Integer, WeakReference<AbstractContraptionEntity>> known = ContraptionHandler.loadedContraptions.get(level);
        if (known.isEmpty()) {
            return List.of();
        }
        List<AbstractContraptionEntity> loaded = new ArrayList<>();
        for (WeakReference<AbstractContraptionEntity> reference : known.values()) {
            AbstractContraptionEntity entity = reference.get();
            if (entity != null && entity.isAlive() && entity.getContraption() != null) {
                loaded.add(entity);
            }
        }
        return loaded;
    }

    /** The contraption the entity stands on or, at any depth, is seated on. Null when there is none. */
    @Nullable
    public static AbstractContraptionEntity aboard(Entity entity) {
        AbstractContraptionEntity seated = ridden(entity);
        return seated != null ? seated : under(entity);
    }

    @Nullable
    private static AbstractContraptionEntity ridden(Entity entity) {
        for (Entity vehicle = entity.getVehicle(); vehicle != null; vehicle = vehicle.getVehicle()) {
            if (vehicle instanceof AbstractContraptionEntity contraption) {
                return contraption;
            }
        }
        return null;
    }

    /** The contraption under the feet, or the one of who the entity rides. */
    @Nullable
    public static AbstractContraptionEntity under(Entity entity) {
        Entity body = entity.getRootVehicle();
        if (body instanceof AbstractContraptionEntity) {
            return null;
        }
        List<AbstractContraptionEntity> loaded = loaded(entity.level());
        for (AbstractContraptionEntity contraption : loaded) {
            if (isTouching(contraption, body)) {
                return contraption;
            }
        }
        // Create leaves the players to their own client, so for the others there is only the place they are at.
        if (!(body instanceof Player)) {
            return null;
        }
        AABB box = body.getBoundingBox();
        AABB feet = new AABB(box.minX, box.minY - FLOOR, box.minZ, box.maxX, box.minY + 0.1, box.maxZ);
        for (AbstractContraptionEntity contraption : loaded) {
            if (collides(contraption, feet)) {
                return contraption;
            }
        }
        return null;
    }

    /** Whether any contraption is carrying the entity. Asked for every entity on every tick, so it makes no list. */
    public static boolean isCarried(Entity entity) {
        for (WeakReference<AbstractContraptionEntity> reference : ContraptionHandler.loadedContraptions.get(entity.level()).values()) {
            AbstractContraptionEntity contraption = reference.get();
            if (contraption != null && contraption.isAlive() && isTouching(contraption, entity)) {
                return true;
            }
        }
        return false;
    }

    /** Whether Create itself is carrying the entity: it does for 3 ticks after the last touch. */
    public static boolean isTouching(AbstractContraptionEntity contraption, Entity entity) {
        MutableInt since = contraption.collidingEntities.get(entity);
        return since != null && since.intValue() <= 3;
    }

    /** The contraptions whose bounds cross a box of the world. */
    public static Collection<AbstractContraptionEntity> intersecting(Level level, AABB box) {
        List<AbstractContraptionEntity> found = new ArrayList<>();
        for (AbstractContraptionEntity contraption : loaded(level)) {
            if (worldBounds(contraption).intersects(box)) {
                found.add(contraption);
            }
        }
        return found;
    }

    /** The bounds of a contraption mounted on a Sable one are in the plot of the latter. */
    public static AABB worldBounds(AbstractContraptionEntity contraption) {
        AABB box = contraption.getBoundingBox();
        SubLevel ship = new CreateHull(contraption).ship();
        return ship == null ? box : around(box, ship.logicalPose(), false);
    }

    /** Whether a block of the contraption is in a box of the world. */
    public static boolean collides(AbstractContraptionEntity contraption, AABB box) {
        if (!worldBounds(contraption).inflate(1.0).intersects(box)) {
            return false;
        }
        CreateHull hull = new CreateHull(contraption);
        return !hull.blocks(contraption.level()).noCollision(null, around(box, hull.pose(), true));
    }

    /** How fast the contraption goes up where the entity is, in blocks per second. */
    public static double verticalSpeed(AbstractContraptionEntity contraption, Entity entity) {
        return new CreateHull(contraption).motionAt(entity.position()).y * 20.0;
    }

    /** Takes along a player Create is not carrying, or only sideways, because their feet are not on the contraption. */
    public static void carry(Player player, AbstractContraptionEntity contraption, Vec3 moved) {
        // Touching the contraption, Create itself already moves the player sideways with it.
        MutableInt sinceTouched = contraption.collidingEntities.get(player);
        Vec3 step = sinceTouched != null && sinceTouched.intValue() <= 1 ? new Vec3(0.0, moved.y, 0.0) : moved;
        if (step.lengthSqr() < 1.0E-12) {
            return;
        }
        Vec3 allowed = Entity.collideBoundingBox(player, step, player.getBoundingBox(), player.level(), List.of());
        player.setPos(player.position().add(allowed));
    }

    /** What a look or a throw meets on a contraption: the block in local coordinates, the distance in the world. */
    public record Pick(CreateHull hull, BlockHitResult hit, double distance) {
    }

    /** The nearest block of a contraption between two points of the world, or null. */
    @Nullable
    public static Pick pick(Entity entity, Vec3 from, Vec3 to) {
        Pick best = null;
        for (AbstractContraptionEntity contraption : intersecting(entity.level(), new AABB(from, to).inflate(1.0))) {
            CreateHull hull = new CreateHull(contraption);
            Pose3dc pose = hull.pose();
            BlockHitResult hit = hull.blocks(entity.level()).clip(new ClipContext(pose.transformPositionInverse(from),
                    pose.transformPositionInverse(to), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, entity));
            double distance = pose.transformPosition(hit.getLocation()).distanceTo(from);
            if (hit.getType() == HitResult.Type.BLOCK && (best == null || distance < best.distance())) {
                best = new Pick(hull, hit, distance);
            }
        }
        return best;
    }

    /** A point of the world in the coordinates Create keeps: they stay the same while the contraption moves. */
    public static Vec3 toLocal(AbstractContraptionEntity contraption, Vec3 point) {
        CreateHull hull = new CreateHull(contraption);
        return hull.pose().transformPositionInverse(point).subtract(Vec3.atLowerCornerOf(hull.origin()));
    }

    public static Vec3 toWorld(AbstractContraptionEntity contraption, Vec3 point) {
        CreateHull hull = new CreateHull(contraption);
        return hull.pose().transformPosition(point.add(Vec3.atLowerCornerOf(hull.origin())));
    }

    /** The contraption these local coordinates of a hull belong to, or null. */
    @Nullable
    public static Hull owner(Level level, Vec3 local) {
        if (!CreateHull.isInside(local.x)) {
            return null;
        }
        for (AbstractContraptionEntity contraption : loaded(level)) {
            CreateHull hull = new CreateHull(contraption);
            if (hull.contains(local)) {
                return hull;
            }
        }
        return null;
    }

    /** The smallest upright box around a turned one. */
    private static AABB around(AABB box, Pose3dc pose, boolean inverse) {
        AABB around = null;
        for (int corner = 0; corner < 8; corner++) {
            Vec3 point = new Vec3((corner & 1) == 0 ? box.minX : box.maxX, (corner & 2) == 0 ? box.minY : box.maxY,
                    (corner & 4) == 0 ? box.minZ : box.maxZ);
            point = inverse ? pose.transformPositionInverse(point) : pose.transformPosition(point);
            around = around == null ? new AABB(point, point) : around.minmax(new AABB(point, point));
        }
        return around;
    }
}
