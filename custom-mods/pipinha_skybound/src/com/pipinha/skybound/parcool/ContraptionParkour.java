package com.pipinha.skybound.parcool;

import com.alrex.parcool.api.action.Action;
import com.alrex.parcool.api.action.ContinuableAction;
import com.alrex.parcool.common.Parkourability;
import com.alrex.parcool.common.action.ParCoolActions;
import com.alrex.parcool.common.action.impl.*;
import com.alrex.parcool.common.zipline.Zipline;
import com.mojang.logging.LogUtils;
import com.pipinha.skybound.hull.CreateDecks;
import com.pipinha.skybound.hull.CreateHull;
import com.pipinha.skybound.hull.Hull;
import com.pipinha.skybound.hull.SableHull;
import com.simibubi.create.content.contraptions.AbstractContraptionEntity;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.companion.math.BoundingBox3d;
import dev.ryanhcode.sable.mixinterface.entity.entity_sublevel_collision.EntityMovementExtension;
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
    /** A longer step is the contraption being put somewhere else, not moving. */
    private static final double MAX_STEP = 8.0;
    private static final double[] PROBE_STEPS = {0.8, 1.6, 2.2};

    private record Choice(int tick, @Nullable Hull hull) {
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
    public static Hull select(Parkourability parkourability, Action action) {
        Player player = parkourability.player();
        boolean doing = action instanceof ContinuableAction continuable && continuable.isDoing();
        Hull held = ((FrameHolder) action).pipinha$getContraption();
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
                return anchor == null ? null : hullAt(player.level(), anchor);
            }
            return action instanceof HideInBlock && player.isLocalPlayer() ? underCrosshair(player) : null;
        }
        if (action instanceof RideZipline) {
            return doing ? Hull.of(Sable.HELPER.getTrackingSubLevel(player)) : withZipline(player);
        }
        if (action instanceof ClimbUp || action instanceof Castaway) {
            // Both start from a ledge measured by HangOn, so they need the same coordinates.
            Hull hung = ((FrameHolder) parkourability.get(ParCoolActions.HANG_ON)).pipinha$getContraption();
            return hung != null && hung.isRemoved() ? null : hung;
        }
        return near(player);
    }

    public static void afterProcess(Player player, Action action, @Nullable Hull used) {
        if (used != null && player.isLocalPlayer() && action.getTickSinceStarted() == 0) {
            LOGGER.info("[parcoolsable] {} started on contraption {} at {}",
                    action.getClass().getSimpleName(), used.name(), player.position());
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
        Hull held = holder.pipinha$getContraption();
        boolean attached = !(action instanceof Grapple grapple) || grapple.isAttached();
        // A tracked player is carried by Sable, and the server follows from the position packets.
        if (held == null || !attached || !player.isLocalPlayer()) {
            return;
        }
        SubLevel ship = held instanceof SableHull sable ? sable.ship() : ((CreateHull) held).ship();
        if (ship != null && Sable.HELPER.getTrackingSubLevel(player) != ship) {
            ((EntityMovementExtension) player).sable$setTrackingSubLevel(ship);
        }
        // Create only carries who has the feet on it.
        if (held instanceof CreateHull create) {
            Vec3 moved = create.ownMotionAt(player.position());
            if (moved.lengthSqr() < MAX_STEP * MAX_STEP) {
                CreateDecks.carry(player, create.contraption(), moved);
            }
        }
    }

    @Nullable
    private static Hull near(Player player) {
        Choice known = CHOICES.get(player);
        if (known == null || known.tick() != player.tickCount) {
            known = new Choice(player.tickCount, findNear(player));
            CHOICES.put(player, known);
        }
        return known.hull() != null && known.hull().isRemoved() ? null : known.hull();
    }

    @Nullable
    private static Hull findNear(Player player) {
        // On a Create contraption mounted on a ship, Sable may still track the ship.
        Hull tracked = Hull.of(CreateDecks.under(player));
        if (tracked == null) {
            tracked = Hull.of(Sable.HELPER.getTrackingSubLevel(player));
        }
        List<Hull> candidates = around(player, 2.5);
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
            for (Hull candidate : candidates) {
                if (!isClear(level, candidate, probe)) {
                    return candidate;
                }
            }
        }
        return tracked;
    }

    private static List<Hull> around(Player player, double reach) {
        List<Hull> found = new ArrayList<>();
        if (player.isPassenger() || player.isSpectator()) {
            return found;
        }
        for (Hull hull : crossing(player.level(), player.getBoundingBox().inflate(reach))) {
            if (isUsable(hull)) {
                found.add(hull);
            }
        }
        return found;
    }

    /** Every contraption, of Sable and of Create, whose bounds cross a box of the world. */
    private static List<Hull> crossing(Level level, AABB box) {
        List<Hull> found = new ArrayList<>();
        for (SubLevel ship : Sable.HELPER.getAllIntersecting(level, new BoundingBox3d(box))) {
            found.add(Hull.of(ship));
        }
        for (AbstractContraptionEntity contraption : CreateDecks.intersecting(level, box)) {
            found.add(Hull.of(contraption));
        }
        return found;
    }

    /** The contraption that has this point among its local coordinates, or null for a point of the world. */
    @Nullable
    public static Hull hullAt(Level level, Vec3 point) {
        SubLevel ship = Sable.HELPER.getContaining(level, point);
        return ship != null ? Hull.of(ship) : CreateDecks.owner(level, point);
    }

    private static boolean isUsable(Hull hull) {
        return !hull.isRemoved() && ContraptionFrame.upDot(hull.pose()) > MIN_UP_DOT;
    }

    private static boolean isClear(Level level, Hull hull, AABB worldBox) {
        return hull.blocks(level).noCollision(recenter(worldBox, hull.pose().transformPositionInverse(worldBox.getCenter())));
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
            return frame.level.noCollision(recenter(box, frame.hull.pose().transformPosition(box.getCenter())).deflate(0.05));
        }
        for (Hull hull : crossing(level, box)) {
            if (!isClear(level, hull, box)) {
                return false;
            }
        }
        return true;
    }

    @Nullable
    private static Hull underCrosshair(Player player) {
        CreateDecks.Pick pick = lookedAt(player);
        if (pick != null) {
            return pick.hull();
        }
        HitResult hit = Minecraft.getInstance().hitResult;
        return hit instanceof BlockHitResult block && hit.getType() == HitResult.Type.BLOCK
                ? Hull.of(Sable.HELPER.getContaining(player.level(), block.getBlockPos())) : null;
    }

    /** The block of a Create contraption the player looks at, which the crosshair of the game goes through, or null. */
    @Nullable
    public static CreateDecks.Pick lookedAt(Player player) {
        Vec3 eye = player.getEyePosition();
        CreateDecks.Pick pick = CreateDecks.pick(player, eye, eye.add(player.getLookAngle().scale(player.blockInteractionRange())));
        HitResult hit = Minecraft.getInstance().hitResult;
        return pick != null && hit != null && hit.getType() != HitResult.Type.MISS
                && Sable.HELPER.distanceSquaredWithSubLevels(player.level(), eye, hit.getLocation()) < pick.distance() * pick.distance()
                ? null : pick;
    }

    @Nullable
    private static Hull withZipline(Player player) {
        if (!player.isLocalPlayer() || !(player.level() instanceof ClientLevel level)
                || Zipline.getHangAbleZipline(level, player) != null) {
            return null;
        }
        for (Hull hull : around(player, 3.0)) {
            // The hooks of a zipline stop working inside a Create contraption: their ropes end when it is assembled.
            if (!(hull instanceof SableHull)) {
                continue;
            }
            try (ContraptionFrame frame = ContraptionFrame.open(player, hull)) {
                if (Zipline.getHangAbleZipline(level, player) != null) {
                    return hull;
                }
            }
        }
        return null;
    }

    /** Turns a local direction kept by an action into the world direction the animations expect. */
    @Nullable
    public static Vec3 directionToWorld(Action action, @Nullable Vec3 direction) {
        Hull held = ((FrameHolder) action).pipinha$getContraption();
        if (direction == null || ContraptionFrame.current() != null || held == null || held.isRemoved()) {
            return direction;
        }
        return direction.yRot((float) ContraptionFrame.yaw(held.renderPose()));
    }

    /** Turns a point into its world position when it is in the local coordinates of a contraption. */
    @Nullable
    public static Vec3 pointToWorld(@Nullable Vec3 point) {
        ClientLevel level = Minecraft.getInstance().level;
        if (point == null || level == null || !Minecraft.getInstance().isSameThread() || ContraptionFrame.current() != null) {
            return point;
        }
        Hull hull = hullAt(level, point);
        return hull == null ? point : hull.renderPose().transformPosition(point);
    }
}
