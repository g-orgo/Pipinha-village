package com.pipinha.skybound.parcool;

import com.alrex.parcool.common.action.InteractingWallDirection;
import com.alrex.parcool.common.action.impl.HangOn;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Finds ledges that HangOn misses. ParCool only looks at a 0.36 block window at the hands once per tick,
 * so anyone falling or sliding faster than that crosses the ledge between two ticks, and in a corner it
 * only accepts a ledge shared by both walls. Works in the world and inside a {@link ContraptionFrame}.
 */
public final class LedgeReach {
    /** How far above the hands a ledge can still be caught at the top of a jump or while falling. */
    private static final double GRAB_ASSIST = 0.3;
    /** Fall per tick that can be undone. Faster falls slide first, which slows the player down. */
    private static final double MAX_RISE = 1.0;
    /** Keeps the grip over small steps and over the movement of a contraption. */
    private static final double HOLD_ASSIST = 0.15;
    // Smaller than the hand window, so no height is skipped between two steps.
    private static final double RISE_STEP = 0.3;
    // The wall beside the body must not count as being in the way of the hands.
    private static final double SIDE_MARGIN = 0.03;
    private static final double MAX_FRICTION = 0.9;

    private LedgeReach() {
    }

    public static double riseFor(Player player, boolean hanging) {
        if (hanging) {
            return HOLD_ASSIST;
        }
        double descent = player.yo - player.getY();
        return player.onGround() || descent < -1.0E-3 ? 0.0 : Math.min(MAX_RISE, descent + GRAB_ASSIST);
    }

    /** Nearest ledge from the hands up to maxRise above them. */
    @Nullable
    public static HangOn.HangState find(
            Player player, @Nullable InteractingWallDirection wall, @Nullable InteractingWallDirection held, double maxRise) {
        Set<InteractingWallDirection> directions = directions(player, wall, held);
        double window = standingBox(player).getYsize() * 0.2;
        double rise = 0.0;
        while (true) {
            for (InteractingWallDirection direction : directions) {
                HangOn.HangState state = at(player, direction, rise, window);
                if (state != null) {
                    return state;
                }
            }
            if (rise >= maxRise) {
                return null;
            }
            rise = Math.min(maxRise, rise + RISE_STEP);
        }
    }

    /** Whether the wall ends below the hands, so the fall leads to a ledge that can be grabbed. */
    public static boolean isLedgeBelowHands(Player player, @Nullable InteractingWallDirection wall) {
        double height = standingBox(player).getYsize();
        for (InteractingWallDirection direction : directions(player, wall, null)) {
            if (at(player, direction, 0.0, height * 1.1) != null) {
                return true;
            }
        }
        return false;
    }

    /** ParCool's own choice first, then the wall already held, then each side by how much it is faced. */
    private static Set<InteractingWallDirection> directions(
            Player player, @Nullable InteractingWallDirection wall, @Nullable InteractingWallDirection held) {
        Set<InteractingWallDirection> directions = new LinkedHashSet<>();
        if (wall != null) {
            directions.add(wall);
        }
        if (held != null) {
            directions.add(held);
        }
        Vec3 look = Vec3.directionFromRotation(0.0F, player.getYRot());
        Arrays.stream(InteractingWallDirection.values())
                .filter(InteractingWallDirection::alongToAxis)
                .sorted(Comparator.comparingDouble(direction -> -direction.asVec().dot(look)))
                .forEach(directions::add);
        return directions;
    }

    @Nullable
    private static HangOn.HangState at(Player player, InteractingWallDirection direction, double rise, double window) {
        Level level = player.level();
        AABB standing = standingBox(player);
        AABB body = standing.deflate(SIDE_MARGIN, 0.0, SIDE_MARGIN);
        double width = standing.getXsize();
        double reach = width * 0.25 + SIDE_MARGIN;
        double reachX = direction.getSignX() * reach;
        double reachZ = direction.getSignZ() * reach;
        if (level.noCollision(player, body.expandTowards(reachX, 0.0, reachZ))) {
            return null;
        }
        if (rise > 0.0 && !level.noCollision(player, body.move(0.0, rise, 0.0))) {
            return null;
        }
        AABB hands = handBox(standing.move(0.0, rise, 0.0), direction);
        if (!level.noCollision(player, hands)) {
            return null;
        }
        double drop = Entity.collideBoundingBox(player, new Vec3(0.0, -window, 0.0), hands, level, Collections.emptyList()).y;
        if (drop <= -window) {
            return null;
        }
        Vec3 center = standing.getCenter();
        BlockPos grabbed = BlockPos.containing(
                center.x + direction.getSignX() * width * 0.75,
                hands.minY + drop - 0.1,
                center.z + direction.getSignZ() * width * 0.75);
        if (!level.isLoaded(grabbed) || level.getBlockState(grabbed).getFriction(level, grabbed, player) > MAX_FRICTION) {
            return null;
        }
        double move = rise + drop;
        AABB legs = new AABB(body.minX, body.minY, body.minZ, body.maxX, body.minY + body.getYsize() / 3.0, body.maxZ)
                .move(0.0, move, 0.0).expandTowards(reachX, 0.0, reachZ);
        return new HangOn.HangState(direction, hands, move, !level.noCollision(legs));
    }

    private static AABB standingBox(Player player) {
        return player.getLocalBoundsForPose(Pose.STANDING).move(player.position());
    }

    private static AABB handBox(AABB standing, InteractingWallDirection direction) {
        Vec3 center = standing.getCenter();
        double height = standing.getYsize();
        double forwardX = direction.getSignX() * standing.getXsize() * 0.75;
        double forwardZ = direction.getSignZ() * standing.getZsize() * 0.75;
        boolean alongX = direction.getSignX() != 0;
        boolean alongZ = direction.getSignZ() != 0;
        return new AABB(
                alongX ? center.x : standing.minX + SIDE_MARGIN,
                standing.maxY + height * 0.125,
                alongZ ? center.z : standing.minZ + SIDE_MARGIN,
                alongX ? center.x + forwardX : standing.maxX - SIDE_MARGIN,
                standing.maxY + height * 0.25,
                alongZ ? center.z + forwardZ : standing.maxZ - SIDE_MARGIN);
    }
}
