package com.pipinha.skybound.shipmap.client;

import com.pipinha.skybound.hull.CreateHull;
import com.pipinha.skybound.shipmap.ShipMapNetwork;
import com.pipinha.skybound.shipmap.ShipMapNetwork.Part;
import com.pipinha.skybound.shipmap.ShipPicture;
import com.simibubi.create.content.contraptions.AbstractContraptionEntity;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.companion.math.Pose3d;
import dev.ryanhcode.sable.companion.math.Pose3dc;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import javax.annotation.Nullable;
import org.joml.Quaterniond;
import org.joml.Vector3d;

/** One contraption of the map, or one mounted on another: its pictures and where it is right now. */
final class ShipPart {
    static final float[] CORNER_U = {0.0F, 0.0F, 1.0F, 1.0F};
    static final float[] CORNER_V = {0.0F, 1.0F, 1.0F, 0.0F};
    /** The server tells the places every 5 ticks. */
    private static final double SYNC_MILLIS = 250.0;

    private final Map<Direction, ShipTexture> textures = new EnumMap<>(Direction.class);
    private Part last;
    private Pose3d from;
    private Pose3d to;
    private long movedAt;

    /** A picture and the places of its corners in the world, in the order of CORNER_U and CORNER_V. */
    record Placed(ShipTexture texture, Vector3d[] corners) {
    }

    void moveTo(Part part) {
        Pose3d next = new Pose3d(new Vector3d(part.position()), new Quaterniond(part.turn()), new Vector3d(part.pivot()),
                new Vector3d(1.0));
        from = to == null ? next : told();
        to = next;
        last = part;
        movedAt = System.currentTimeMillis();
    }

    void show(ShipPicture picture) {
        ShipTexture old = textures.put(picture.side(), new ShipTexture(picture, BlockPos.containing(to.position().x, to.position().y, to.position().z)));
        if (old != null) {
            old.release();
        }
    }

    void release() {
        textures.values().forEach(ShipTexture::release);
        textures.clear();
    }

    @Nullable
    Placed placed() {
        if (textures.isEmpty()) {
            return null;
        }
        Pose3dc pose = live();
        if (pose == null) {
            pose = told();
        }
        ShipTexture texture = null;
        double highest = -2.0;
        for (Map.Entry<Direction, ShipTexture> entry : textures.entrySet()) {
            Direction side = entry.getKey();
            double height = pose.orientation().transform(new Vector3d(side.getStepX(), side.getStepY(), side.getStepZ())).y;
            if (height > highest) {
                highest = height;
                texture = entry.getValue();
            }
        }
        Vector3d[] corners = new Vector3d[CORNER_U.length];
        for (int i = 0; i < corners.length; i++) {
            corners[i] = pose.transformPosition(
                    texture.picture.at(CORNER_U[i] * texture.picture.width(), CORNER_V[i] * texture.picture.height()));
        }
        return new Placed(texture, corners);
    }

    /** Between the last two places the server told. */
    private Pose3d told() {
        double progress = Mth.clamp((System.currentTimeMillis() - movedAt) / SYNC_MILLIS, 0.0, 1.0);
        return from.lerp(to, progress, new Pose3d());
    }

    /** Where the game is drawing it, when it is near enough to be loaded here: what the server tells is a little late. */
    @Nullable
    private Pose3dc live() {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            return null;
        }
        if (last.entity() == ShipMapNetwork.NO_ENTITY) {
            var container = SubLevelContainer.getContainer(level);
            return container != null && container.getSubLevel(last.id()) instanceof ClientSubLevel ship && !ship.isRemoved()
                    ? ship.renderPose() : null;
        }
        if (level.getEntity(last.entity()) instanceof AbstractContraptionEntity contraption
                && contraption.getUUID().equals(last.id()) && contraption.isAlive() && contraption.getContraption() != null) {
            CreateHull hull = new CreateHull(contraption);
            Pose3d pose = new Pose3d(hull.renderPose());
            BlockPos origin = hull.origin();
            pose.rotationPoint().sub(origin.getX(), origin.getY(), origin.getZ());
            return pose;
        }
        return null;
    }
}
