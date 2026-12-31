package com.pipinha.skybound.aboard;

import com.mojang.logging.LogUtils;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.mixinhelpers.CanFallAtleastHelper;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

/**
 * Whether a pose fits a player aboard a contraption. Sable tests the player's box against the deck where it was
 * at the start of the tick, but by then the player has already moved with it. The deck underfoot counts as an
 * obstacle, no pose fits, and the game keeps the old one: the eyes never go down when sneaking.
 */
public final class PoseRoom {
    private static final Logger LOGGER = LogUtils.getLogger();
    /** The deck the player stands on may touch the feet; it says nothing about headroom. */
    private static final double FEET_MARGIN = 0.0625;
    private static final double EPSILON = 1.0E-7;
    private static boolean logged;

    private PoseRoom() {
    }

    /** Second opinion, only for a pose that Sable refused. */
    public static boolean fitsAboard(Player player, Pose pose) {
        SubLevel deck = Sable.HELPER.getTrackingSubLevel(player);
        if (deck == null) {
            return false;
        }
        Level level = player.level();
        Vec3 position = player.position();
        AABB box = player.getDimensions(pose).makeBoundingBox(position).deflate(EPSILON);
        if (!level.noCollision(player, box)) {
            return false;
        }
        AABB body = new AABB(box.minX, box.minY + FEET_MARGIN, box.minZ, box.maxX, box.maxY, box.maxZ);
        // Before moving the player matches the deck's last pose; after moving, its current one.
        Vec3 back = deck.lastPose().transformPosition(deck.logicalPose().transformPositionInverse(position))
                .subtract(position);
        boolean fits = clear(level, body.move(back)) || clear(level, body);
        if (fits && !logged) {
            logged = true;
            LOGGER.info("[PoseRoom] {} fits aboard after Sable refused it (deck moved {} this tick, client={})",
                    pose, back.scale(-1.0), level.isClientSide);
        }
        return fits;
    }

    private static boolean clear(Level level, AABB box) {
        return CanFallAtleastHelper.canFallAtleastWithSubLevels(level, box) == null;
    }
}
