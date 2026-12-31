package com.pipinha.freelook.compat;

import com.github.exopandora.shouldersurfing.api.math.Vec2f;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.entity.EntitySubLevelUtil;
import dev.ryanhcode.sable.mixinterface.clip_overwrite.ClipContextExtension;
import dev.ryanhcode.sable.mixinterface.clip_overwrite.LevelPoseProviderExtension;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;

/**
 * What Sable's own Shoulder Surfing support no longer does since Shoulder Surfing 5.3 moved its classes.
 * The only class that touches Sable types: callers check isLoaded first.
 */
public final class SableCompat {

    private static final boolean LOADED = ModList.get().isLoaded("sable");

    private SableCompat() {
    }

    public static boolean isLoaded() {
        return LOADED;
    }

    /** Distance between two points, either of which may be inside the plot of a contraption. */
    public static double distance(Level level, Vec3 from, Vec3 to) {
        return Math.sqrt(Sable.HELPER.distanceSquaredWithSubLevels(level, from, to));
    }

    /** The nearest contraption block between the two points, in world coordinates, or null. */
    public static BlockHitResult clipContraptions(BlockGetter getter, Entity entity, Vec3 from, Vec3 to, float partialTick) {
        if (!(getter instanceof Level level) || !(level instanceof LevelPoseProviderExtension poses)) {
            return null;
        }
        ClipContext context = new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, entity);
        ((ClipContextExtension) context).sable$setIgnoreMainLevel(true);
        // The camera is placed between two ticks, so the contraption has to be where it is drawn.
        poses.sable$pushPoseSupplier(subLevel -> ((ClientSubLevel) subLevel).renderPose(partialTick));
        try {
            BlockHitResult hit = level.clip(context);
            if (hit.getType() == HitResult.Type.MISS) {
                return null;
            }
            SubLevel subLevel = Sable.HELPER.getContaining(level, hit.getLocation());
            if (subLevel == null) {
                return hit;
            }
            Vec3 world = poses.sable$getPose(subLevel).transformPosition(hit.getLocation());
            return new BlockHitResult(world, hit.getDirection(), hit.getBlockPos(), hit.isInside());
        } finally {
            poses.sable$popPoseSupplier();
        }
    }

    /** A point of the world as an entity mounted on a contraption sees it: in the plot, or the same one on none. */
    static Vec3 toParent(Entity mounted, Vec3 point, float partialTick) {
        return Sable.HELPER.getContaining(mounted) instanceof ClientSubLevel ship
                ? ship.renderPose(partialTick).transformPositionInverse(point) : point;
    }

    static Vec3 fromParent(Entity mounted, Vec3 point, float partialTick) {
        return Sable.HELPER.getContaining(mounted) instanceof ClientSubLevel ship
                ? ship.renderPose(partialTick).transformPosition(point) : point;
    }

    /**
     * A rider's rotation is relative to the contraption of the seat, and Sable converts the player's when
     * mounting and dismounting. This converts the camera's the same way.
     */
    public static Vec2f convertLook(Player player, Entity oldVehicle, Entity newVehicle, Vec2f rotation) {
        SubLevel left = containing(player, oldVehicle);
        SubLevel entered = containing(player, newVehicle);
        if (left == entered) {
            return rotation;
        }
        Vec3 look = Vec3.directionFromRotation(rotation.x(), rotation.y());
        if (left != null) {
            look = left.logicalPose().transformNormal(look);
        }
        if (entered != null) {
            look = entered.logicalPose().transformNormalInverse(look);
        }
        float pitch = (float) -Math.toDegrees(Math.asin(Mth.clamp(look.y, -1.0, 1.0)));
        float yaw = (float) Math.toDegrees(Math.atan2(-look.x, look.z));
        return new Vec2f(pitch, yaw);
    }

    /** The point a rider has to look at, with a rotation relative to the contraption, to face the target. */
    public static Vec3 targetForRider(Player player, Vec3 target) {
        SubLevel subLevel = containing(player, player.getVehicle());
        if (subLevel == null) {
            return target;
        }
        Vec3 eye = player.getEyePosition();
        Vec3 world = Sable.HELPER.projectOutOfSubLevel(player.level(), target);
        return eye.add(subLevel.logicalPose().transformNormalInverse(world.subtract(eye)));
    }

    private static SubLevel containing(Player player, Entity vehicle) {
        return vehicle == null || !EntitySubLevelUtil.shouldKick(player) ? null : Sable.HELPER.getContaining(vehicle);
    }
}
