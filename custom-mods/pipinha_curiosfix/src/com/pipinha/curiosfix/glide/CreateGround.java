package com.pipinha.curiosfix.glide;

import com.simibubi.create.content.contraptions.AbstractContraptionEntity;
import com.simibubi.create.content.contraptions.Contraption;
import com.simibubi.create.content.contraptions.ContraptionHandler;
import java.lang.ref.WeakReference;
import java.util.function.UnaryOperator;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Create contraption blocks (train, elevator, piston, bearing, cart...) count as solid ground for the paraglider slot
 * check. They are inside an entity, where the collisions of the level do not reach.
 */
final class CreateGround {

    private CreateGround() {
    }

    /** True when any contraption block collides with the world-space box around the player. */
    static boolean hasCollision(Player player, AABB area, boolean sable) {
        for (WeakReference<AbstractContraptionEntity> reference
                : ContraptionHandler.loadedContraptions.get(player.level()).values()) {
            AbstractContraptionEntity entity = reference.get();
            if (entity == null || !entity.isAlive() || entity.getContraption() == null) {
                continue;
            }
            // One mounted on a Sable contraption has its place in the plot of the latter.
            AABB parent = sable ? SableGround.toParent(entity, area) : area;
            if (entity.getBoundingBox().inflate(1.0).intersects(parent)
                    && collides(entity.getContraption(), around(parent, point -> entity.toLocalVector(point, 1.0F)))) {
                return true;
            }
        }
        return false;
    }

    private static boolean collides(Contraption contraption, AABB box) {
        for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(box.minX, box.minY - 1.0, box.minZ),
                BlockPos.containing(box.maxX, box.maxY, box.maxZ))) {
            StructureTemplate.StructureBlockInfo info = contraption.getBlocks().get(pos);
            if (info == null || contraption.isHiddenInPortal(pos)) {
                continue;
            }
            VoxelShape shape = info.state().getCollisionShape(contraption.getContraptionWorld(), pos);
            for (AABB part : shape.toAabbs()) {
                if (part.move(pos).intersects(box)) {
                    return true;
                }
            }
        }
        return false;
    }

    /** The smallest upright box around the eight corners after a turn. */
    static AABB around(AABB box, UnaryOperator<Vec3> turn) {
        AABB around = null;
        for (int corner = 0; corner < 8; corner++) {
            Vec3 point = turn.apply(new Vec3((corner & 1) == 0 ? box.minX : box.maxX,
                    (corner & 2) == 0 ? box.minY : box.maxY, (corner & 4) == 0 ? box.minZ : box.maxZ));
            AABB dot = new AABB(point, point);
            around = around == null ? dot : around.minmax(dot);
        }
        return around;
    }
}
