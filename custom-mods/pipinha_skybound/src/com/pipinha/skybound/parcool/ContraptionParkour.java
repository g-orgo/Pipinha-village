package com.pipinha.skybound.parcool;

import com.alrex.parcool.api.action.Action;
import com.alrex.parcool.api.action.ContinuableAction;
import com.alrex.parcool.common.Parkourability;
import com.alrex.parcool.common.action.ParCoolActions;
import com.alrex.parcool.common.action.impl.*;
import com.alrex.parcool.common.zipline.Zipline;
import com.mojang.logging.LogUtils;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.companion.math.BoundingBox3d;
import dev.ryanhcode.sable.mixinterface.entity.entity_sublevel_collision.EntityMovementExtension;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

/** Client side: decides which contraption, if any, each ParCool action is acting on. */
public final class ContraptionParkour {
    private static final Logger LOGGER = LogUtils.getLogger();
    // Past roughly 37 degrees of lean the walls of the contraption are no longer walls to the player.
    private static final double MIN_UP_DOT = 0.8;
    private static final double[] PROBE_STEPS = {0.8, 1.6, 2.2};

    private record Choice(int tick, @Nullable SubLevel subLevel) {
    }

    private static final Map<Player, Choice> CHOICES = new WeakHashMap<>();

    private ContraptionParkour() {
    }

    /** Actions that look at blocks. The others only use motion and already work on contraptions. */
    public static boolean usesBlocks(Action action) {
        return action instanceof HangOn || action instanceof HangDown || action instanceof ClimbUp
                || action instanceof Castaway || action instanceof Vault || action instanceof WallJump
                || action instanceof WallRun || action instanceof HorizontalWallRun || action instanceof SlideDown
                || action instanceof PoleClimb || action instanceof TrickJump || action instanceof HideInBlock
                || action instanceof RideZipline || action instanceof Grapple;
    }

    @Nullable
    public static SubLevel select(Parkourability parkourability, Action action) {
        Player player = parkourability.player();
        boolean doing = action instanceof ContinuableAction continuable && continuable.isDoing();
        SubLevel held = ((FrameHolder) action).pipinha$getContraption();
        if (held != null && held.isRemoved()) {
            held = null;
        }
        if (doing && player.isLocalPlayer()) {
            return held;
        }
        if (action instanceof PlotAnchored anchored) {
            // Other players: the synchronized point is already in plot coordinates.
            if (doing) {
                Vec3 anchor = anchored.pipinha$getAnchorPoint();
                return anchor == null ? null : Sable.HELPER.getContaining(player.level(), anchor);
            }
            return action instanceof HideInBlock && player.isLocalPlayer() ? underCrosshair(player.level()) : null;
        }
        if (action instanceof RideZipline) {
            return doing ? Sable.HELPER.getTrackingSubLevel(player) : withZipline(player);
        }
        if (action instanceof ClimbUp || action instanceof Castaway) {
            // Both start from a ledge measured by HangOn, so they need the same coordinates.
            SubLevel hung = ((FrameHolder) parkourability.get(ParCoolActions.HANG_ON)).pipinha$getContraption();
            return hung != null && hung.isRemoved() ? null : hung;
        }
        return near(player);
    }

    public static void afterProcess(Player player, Action action, @Nullable SubLevel used) {
        if (used != null && player.isLocalPlayer() && action.getTickSinceStarted() == 0) {
            LOGGER.info("[parcoolsable] {} started on contraption {} at {}",
                    action.getClass().getSimpleName(), used.getUniqueId(), player.position());
        }
        if (!(action instanceof ContinuableAction continuable) || !continuable.isDoing()) {
            return;
        }
        FrameHolder holder = (FrameHolder) action;
        // The local grapple picks its contraption when it is thrown.
        boolean thrown = action instanceof Grapple && player.isLocalPlayer();
        if (!thrown) {
            holder.pipinha$setContraption(used);
        }
        SubLevel held = holder.pipinha$getContraption();
        boolean attached = !(action instanceof Grapple grapple) || grapple.isAttached();
        // A tracked player is carried by Sable, and the server follows from the position packets.
        if (held != null && attached && player.isLocalPlayer() && Sable.HELPER.getTrackingSubLevel(player) != held) {
            ((EntityMovementExtension) player).sable$setTrackingSubLevel(held);
        }
    }

    @Nullable
    private static SubLevel near(Player player) {
        Choice known = CHOICES.get(player);
        if (known == null || known.tick() != player.tickCount) {
            known = new Choice(player.tickCount, findNear(player));
            CHOICES.put(player, known);
        }
        return known.subLevel() != null && known.subLevel().isRemoved() ? null : known.subLevel();
    }

    @Nullable
    private static SubLevel findNear(Player player) {
        SubLevel tracked = Sable.HELPER.getTrackingSubLevel(player);
        List<SubLevel> candidates = around(player, 2.5);
        if (tracked != null && isUsable(tracked)) {
            candidates.remove(tracked);
        } else {
            tracked = null;
        }
        if (tracked == null && candidates.isEmpty()) {
            return null;
        }
        AABB body = player.getBoundingBox();
        List<AABB> probes = new ArrayList<>();
        probes.add(new AABB(body.minX - 0.2, body.minY + 0.15, body.minZ - 0.2, body.maxX + 0.2, body.maxY + 1.1, body.maxZ + 0.2));
        Vec3 heading = new Vec3(player.getX() - player.xo, 0.0, player.getZ() - player.zo);
        if (heading.lengthSqr() > 0.0025) {
            AABB aboveStep = new AABB(body.minX, body.minY + 0.65, body.minZ, body.maxX, body.maxY, body.maxZ);
            for (double step : PROBE_STEPS) {
                probes.add(aboveStep.move(heading.normalize().scale(step)));
            }
        }
        Level level = player.level();
        for (AABB probe : probes) {
            if (tracked != null && !isClear(level, tracked, probe)) {
                return tracked;
            }
            if (!level.noCollision(probe)) {
                return null;
            }
            for (SubLevel candidate : candidates) {
                if (!isClear(level, candidate, probe)) {
                    return candidate;
                }
            }
        }
        return tracked;
    }

    private static List<SubLevel> around(Player player, double reach) {
        List<SubLevel> found = new ArrayList<>();
        if (player.isPassenger() || player.isSpectator()) {
            return found;
        }
        for (SubLevel subLevel : Sable.HELPER.getAllIntersecting(player.level(), new BoundingBox3d(player.getBoundingBox().inflate(reach)))) {
            if (isUsable(subLevel)) {
                found.add(subLevel);
            }
        }
        return found;
    }

    private static boolean isUsable(SubLevel subLevel) {
        return !subLevel.isRemoved() && ContraptionFrame.upDot(subLevel.logicalPose()) > MIN_UP_DOT;
    }

    private static boolean isClear(Level level, SubLevel subLevel, AABB worldBox) {
        return level.noCollision(recenter(worldBox, subLevel.logicalPose().transformPositionInverse(worldBox.getCenter())));
    }

    private static AABB recenter(AABB box, Vec3 center) {
        return AABB.ofSize(center, box.getXsize(), box.getYsize(), box.getZsize());
    }

    /** Checks the free space ParCool cannot see: contraptions from the world, the world from a contraption. */
    public static boolean isClearOutside(Level level, AABB box) {
        if (!level.isClientSide()) {
            return true;
        }
        ContraptionFrame frame = ContraptionFrame.current();
        if (frame != null) {
            return level.noCollision(recenter(box, frame.subLevel.logicalPose().transformPosition(box.getCenter())).deflate(0.05));
        }
        for (SubLevel subLevel : Sable.HELPER.getAllIntersecting(level, new BoundingBox3d(box))) {
            if (!isClear(level, subLevel, box)) {
                return false;
            }
        }
        return true;
    }

    @Nullable
    private static SubLevel underCrosshair(Level level) {
        HitResult hit = Minecraft.getInstance().hitResult;
        return hit instanceof BlockHitResult block && hit.getType() == HitResult.Type.BLOCK
                ? Sable.HELPER.getContaining(level, block.getBlockPos()) : null;
    }

    @Nullable
    private static SubLevel withZipline(Player player) {
        if (!player.isLocalPlayer() || !(player.level() instanceof ClientLevel level)
                || Zipline.getHangAbleZipline(level, player) != null) {
            return null;
        }
        for (SubLevel subLevel : around(player, 3.0)) {
            try (ContraptionFrame frame = ContraptionFrame.open(player, subLevel)) {
                if (Zipline.getHangAbleZipline(level, player) != null) {
                    return subLevel;
                }
            }
        }
        return null;
    }

    /** Turns a plot direction kept by an action into the world direction the animations expect. */
    @Nullable
    public static Vec3 directionToWorld(Action action, @Nullable Vec3 direction) {
        SubLevel held = ((FrameHolder) action).pipinha$getContraption();
        if (direction == null || ContraptionFrame.current() != null || !(held instanceof ClientSubLevel client) || held.isRemoved()) {
            return direction;
        }
        return direction.yRot((float) ContraptionFrame.yaw(client.renderPose()));
    }

    /** Turns a point into its world position when it lies in the plot of a contraption. */
    @Nullable
    public static Vec3 pointToWorld(@Nullable Vec3 point) {
        ClientLevel level = Minecraft.getInstance().level;
        if (point == null || level == null || !Minecraft.getInstance().isSameThread() || ContraptionFrame.current() != null) {
            return point;
        }
        return Sable.HELPER.getContaining(level, point) instanceof ClientSubLevel client
                ? client.renderPose().transformPosition(point) : point;
    }
}
