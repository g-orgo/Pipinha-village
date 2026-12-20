package com.pipinha.cinematictoms.ship;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.logging.LogUtils;
import com.pipinha.cinematictoms.mixin.ship.EntityPositionAccessor;
import com.pipinha.cinematictoms.mixin.ship.MainCameraAccessor;
import dev.dyslexic.cinematic.client.CameraRig;
import dev.dyslexic.cinematic.client.Picking;
import dev.dyslexic.cinematic.client.Scene;
import dev.dyslexic.cinematic.client.SceneRenderer;
import dev.dyslexic.cinematic.station.StationKind;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.companion.ClientSubLevelAccess;
import dev.ryanhcode.sable.companion.math.Pose3dc;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;
import org.joml.Quaterniond;
import org.joml.Quaternionf;
import org.joml.Vector3d;
import org.slf4j.Logger;

/**
 * Cinematic scenes aboard a Sable contraption. Its blocks live in a plot about 20 million blocks
 * away, while the player and the camera stay in the world. Each Cinematic entry point runs again
 * with the player and the camera brought into the plot, so the whole scene is worked out there;
 * only the final camera pose and the drawing are taken back to the world.
 */
public final class ShipScene {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static boolean inPlot;

    private ShipScene() {
    }

    private static final class PlotCamera extends Camera {
        PlotCamera(Vec3 pos, float yaw, float pitch) {
            setRotation(yaw, pitch);
            setPosition(pos);
        }
    }

    private static Pose3dc poseAt(BlockPos pos) {
        if (!ShipDistance.SABLE || pos == null) {
            return null;
        }
        ClientSubLevelAccess ship = Sable.HELPER.getContainingClient((Vec3i) pos);
        return ship == null ? null : ship.renderPose();
    }

    private static BlockPos stationPos() {
        return Scene.station == null ? null : Scene.station.pos;
    }

    private static Quaterniond rotationOf(float yaw, float pitch, float roll) {
        return new Quaterniond().rotationYXZ(Math.PI - Math.toRadians(yaw), -Math.toRadians(pitch), -Math.toRadians(roll));
    }

    private static CameraRig.Pose poseOf(Vec3 pos, Quaterniond rotation) {
        Vector3d angles = rotation.getEulerAnglesYXZ(new Vector3d());
        return new CameraRig.Pose(pos, (float) Math.toDegrees(Math.PI - angles.y), (float) -Math.toDegrees(angles.x),
                (float) -Math.toDegrees(angles.z));
    }

    private static CameraRig.Pose toPlot(Pose3dc ship, Vec3 pos, float yaw, float pitch) {
        return poseOf(ship.transformPositionInverse(pos), new Quaterniond(ship.orientation()).conjugate().mul(rotationOf(yaw, pitch, 0.0f)));
    }

    private static CameraRig.Pose toWorld(Pose3dc ship, CameraRig.Pose pose) {
        return poseOf(ship.transformPosition(pose.pos()), new Quaterniond(ship.orientation()).mul(rotationOf(pose.yaw(), pose.pitch(), pose.roll())));
    }

    private static float headingOf(Pose3dc ship) {
        Vec3 south = ship.transformNormal(new Vec3(0.0, 0.0, 1.0));
        return (float) Math.toDegrees(Math.atan2(-south.x, south.z));
    }

    // Runs the action with the player and the main camera in the plot. Only the fields are swapped,
    // and put back right after, so nothing is moved in the world and nothing is sent to the server.
    private static void inPlot(Pose3dc ship, Runnable action) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        EntityPositionAccessor fields = (EntityPositionAccessor) player;
        MainCameraAccessor renderer = (MainCameraAccessor) mc.gameRenderer;
        Camera camera = mc.gameRenderer.getMainCamera();
        Vec3 pos = player.position();
        BlockPos block = player.blockPosition();
        AABB box = player.getBoundingBox();
        Vec3 last = new Vec3(player.xo, player.yo, player.zo);
        Vec3 old = new Vec3(player.xOld, player.yOld, player.zOld);
        float heading = headingOf(ship);
        Vec3 local = ship.transformPositionInverse(pos);
        Vec3 localLast = ship.transformPositionInverse(last);
        Vec3 localOld = ship.transformPositionInverse(old);
        CameraRig.Pose view = toPlot(ship, camera.getPosition(), camera.getYRot(), camera.getXRot());
        inPlot = true;
        try {
            fields.pipinha$setPosition(local);
            fields.pipinha$setBlockPosition(BlockPos.containing(local));
            player.setBoundingBox(box.move(local.subtract(pos)));
            setPrevious(player, localLast, localOld);
            turn(player, -heading);
            renderer.pipinha$setMainCamera(new PlotCamera(view.pos(), view.yaw(), view.pitch()));
            action.run();
        } finally {
            renderer.pipinha$setMainCamera(camera);
            turn(player, heading);
            setPrevious(player, last, old);
            player.setBoundingBox(box);
            fields.pipinha$setBlockPosition(block);
            fields.pipinha$setPosition(pos);
            inPlot = false;
        }
    }

    private static void setPrevious(LocalPlayer player, Vec3 last, Vec3 old) {
        player.xo = last.x;
        player.yo = last.y;
        player.zo = last.z;
        player.xOld = old.x;
        player.yOld = old.y;
        player.zOld = old.z;
    }

    private static void turn(LocalPlayer player, float degrees) {
        player.setYRot(player.getYRot() + degrees);
        player.yRotO += degrees;
        player.setYHeadRot(player.getYHeadRot() + degrees);
        player.yHeadRotO += degrees;
    }

    private static Pose3dc shipFor(BlockPos pos) {
        return inPlot || Minecraft.getInstance().player == null ? null : poseAt(pos);
    }

    /** True when the action ran in the plot, so the original call must be cancelled. */
    public static boolean run(Runnable action) {
        Pose3dc ship = shipFor(stationPos());
        if (ship == null) {
            return false;
        }
        inPlot(ship, action);
        return true;
    }

    public static boolean begin(BlockPos pos, StationKind kind) {
        Pose3dc ship = shipFor(pos);
        if (ship == null) {
            return false;
        }
        inPlot(ship, () -> Scene.begin(pos, kind));
        LOGGER.info("[CinematicShip] {} at {} aboard a contraption: phase={} player in plot={} {}", kind, pos.toShortString(), Scene.phase,
                ship.transformPositionInverse(Minecraft.getInstance().player.position()), Scene.phase == Scene.Phase.NONE ? "refused: " + Scene.refused : "");
        return true;
    }

    /** Distance from the player to a point of the station, brought into the plot when needed. */
    public static double distance(Vec3 player, Vec3 point) {
        Pose3dc ship = shipFor(stationPos());
        return (ship == null ? player : ship.transformPositionInverse(player)).distanceTo(point);
    }

    /** The scene's camera pose in the world, or null when the scene is not aboard a contraption. */
    public static CameraRig.Pose camera(Vec3 pos, float yaw, float pitch) {
        Pose3dc ship = shipFor(stationPos());
        if (ship == null) {
            return null;
        }
        CameraRig.Pose live = toPlot(ship, pos, yaw, pitch);
        CameraRig.Pose[] scene = new CameraRig.Pose[1];
        inPlot(ship, () -> scene[0] = CameraRig.override(live.pos(), live.yaw(), live.pitch()));
        if (scene[0] == null) {
            return null;
        }
        DeckTilt.hold();
        return toWorld(ship, scene[0]);
    }

    public static boolean capture(RenderLevelStageEvent event) {
        Pose3dc ship = shipFor(stationPos());
        if (ship == null) {
            return false;
        }
        RenderLevelStageEvent local = plotEvent(ship, event);
        inPlot(ship, () -> Picking.capture(local));
        return true;
    }

    public static boolean render(RenderLevelStageEvent event) {
        Pose3dc ship = shipFor(stationPos());
        if (ship == null) {
            return false;
        }
        RenderLevelStageEvent local = plotEvent(ship, event);
        inPlot(ship, () -> SceneRenderer.render(local));
        return true;
    }

    private static RenderLevelStageEvent plotEvent(Pose3dc ship, RenderLevelStageEvent event) {
        Quaternionf turn = new Quaternionf(ship.orientation());
        Camera world = event.getCamera();
        CameraRig.Pose view = toPlot(ship, world.getPosition(), world.getYRot(), world.getXRot());
        Camera camera = new PlotCamera(view.pos(), view.yaw(), view.pitch());
        camera.rotation().set(new Quaternionf(turn).conjugate().mul(world.rotation()));
        Matrix4f modelView = new Matrix4f(event.getModelViewMatrix()).rotate(turn);
        PoseStack pose = new PoseStack();
        pose.last().pose().set(event.getPoseStack().last().pose());
        pose.last().normal().set(event.getPoseStack().last().normal());
        pose.mulPose(turn);
        Frustum frustum = new Frustum(modelView, event.getProjectionMatrix());
        frustum.prepare(view.pos().x, view.pos().y, view.pos().z);
        return new RenderLevelStageEvent(event.getStage(), event.getLevelRenderer(), pose, modelView, event.getProjectionMatrix(),
                event.getRenderTick(), event.getPartialTick(), camera, frustum);
    }
}
