package com.pipinha.skybound.hull;

import com.simibubi.create.content.contraptions.AbstractContraptionEntity;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.companion.math.BoundingBox3i;
import dev.ryanhcode.sable.companion.math.BoundingBox3ic;
import dev.ryanhcode.sable.companion.math.JOMLConversion;
import dev.ryanhcode.sable.companion.math.Pose3d;
import dev.ryanhcode.sable.companion.math.Pose3dc;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import java.util.function.BiConsumer;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3d;
import org.joml.Quaterniond;
import org.joml.Vector3d;

/**
 * A Create contraption. Its blocks are inside an entity, with coordinates around zero that would be mistaken for the
 * middle of the world, so here each contraption gets a place of its own past the edge of the world: see origin().
 */
public record CreateHull(AbstractContraptionEntity contraption) implements Hull {
    // The world ends at 30 million, and a packed BlockPos holds up to 33.5 million on each side.
    private static final int FIRST = 30_200_000;
    private static final int SPACING = 1024;
    private static final int PER_ROW = 3000;
    private static final int ROWS = 20_000;
    private static final Vec3 CENTER = new Vec3(0.5, 0.5, 0.5);

    /** What is added to a position of the contraption to give the local coordinates of the hull. */
    public BlockPos origin() {
        int id = this.contraption.getId();
        return new BlockPos(FIRST + id % PER_ROW * SPACING + SPACING / 2, 0, id / PER_ROW % ROWS * SPACING + SPACING / 2);
    }

    /** Every block with its local position. */
    public void eachBlock(BiConsumer<BlockPos, BlockState> action) {
        BlockPos origin = this.origin();
        this.contraption.getContraption().getBlocks().forEach((pos, info) -> action.accept(pos.offset(origin), info.state()));
    }

    /** The first and the last block on each axis. */
    @Nullable
    public BoundingBox3ic blockBounds() {
        AABB box = this.contraption.getContraption().bounds;
        if (box == null) {
            return null;
        }
        BlockPos origin = this.origin();
        return new BoundingBox3i(
                origin.getX() + Mth.floor(box.minX), origin.getY() + Mth.floor(box.minY), origin.getZ() + Mth.floor(box.minZ),
                origin.getX() + Mth.ceil(box.maxX) - 1, origin.getY() + Mth.ceil(box.maxY) - 1, origin.getZ() + Mth.ceil(box.maxZ) - 1);
    }

    /** Whether these are local coordinates of some Create contraption. */
    static boolean isInside(double x) {
        return x >= FIRST && x < FIRST + (double) PER_ROW * SPACING;
    }

    boolean contains(Vec3 local) {
        BlockPos origin = this.origin();
        return Math.abs(local.x - origin.getX()) <= SPACING / 2.0 && Math.abs(local.z - origin.getZ()) <= SPACING / 2.0;
    }

    /** The Sable contraption this one is mounted on, or null. */
    @Nullable
    public SubLevel ship() {
        SubLevel ship = Sable.HELPER.getContaining((Entity) this.contraption);
        return ship == null || ship.isRemoved() ? null : ship;
    }

    @Override
    public boolean isRemoved() {
        return !this.contraption.isAlive() || this.contraption.getContraption() == null;
    }

    @Override
    public Pose3dc pose() {
        SubLevel ship = this.ship();
        return this.pose(this.contraption.getAnchorVec(), 1.0F, ship == null ? null : ship.logicalPose());
    }

    @Override
    public Pose3dc lastPose() {
        SubLevel ship = this.ship();
        return this.pose(this.contraption.getPrevAnchorVec(), 0.0F, ship == null ? null : new SableHull(ship).lastPose());
    }

    /** Where it is now on a ship that is still where it was before its last tick. */
    public Pose3dc poseBeforeShip() {
        SubLevel ship = this.ship();
        return this.pose(this.contraption.getAnchorVec(), 1.0F, ship == null ? null : new SableHull(ship).lastPose());
    }

    /** Like motionAt, without what the ship it is mounted on moved: Sable takes care of that part. */
    public Vec3 ownMotionAt(Vec3 point) {
        SubLevel ship = this.ship();
        Pose3dc before = this.pose(this.contraption.getPrevAnchorVec(), 0.0F, ship == null ? null : ship.logicalPose());
        return this.pose().transformPosition(before.transformPositionInverse(point)).subtract(point);
    }

    @Override
    public Pose3dc renderPose() {
        float partialTick = Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(true);
        Vec3 anchor = this.contraption.getPrevAnchorVec().lerp(this.contraption.getAnchorVec(), partialTick);
        return this.pose(anchor, partialTick,
                this.ship() instanceof ClientSubLevel client ? client.renderPose() : null);
    }

    /** The same steps as AbstractContraptionEntity.toGlobalVector: a turn around the middle of the anchor block. */
    private Pose3dc pose(Vec3 anchor, float partialTick, @Nullable Pose3dc ship) {
        Matrix3d axes = new Matrix3d(
                this.axis(1.0, 0.0, 0.0, partialTick), this.axis(0.0, 1.0, 0.0, partialTick), this.axis(0.0, 0.0, 1.0, partialTick));
        Quaterniond turn = new Quaterniond().setFromUnnormalized(axes);
        Vector3d position = JOMLConversion.toJOML(anchor.add(CENTER));
        if (ship != null) {
            ship.transformPosition(position);
            turn.premul(ship.orientation());
        }
        Vector3d middle = JOMLConversion.toJOML(Vec3.atCenterOf(this.origin()));
        return new Pose3d(position, turn, middle, new Vector3d(1.0));
    }

    private Vector3d axis(double x, double y, double z, float partialTick) {
        return JOMLConversion.toJOML(this.contraption.applyRotation(new Vec3(x, y, z), partialTick));
    }

    @Override
    public Level blocks(Level level) {
        return HullLevel.of(this);
    }

    @Override
    public String name() {
        return "Create " + this.contraption.getId() + " (" + this.contraption.getContraption().getClass().getSimpleName() + ")";
    }
}
