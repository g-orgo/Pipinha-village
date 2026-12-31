package com.pipinha.freelook.compat;

import com.simibubi.create.content.contraptions.AbstractContraptionEntity;
import com.simibubi.create.content.contraptions.Contraption;
import com.simibubi.create.content.contraptions.ContraptionHandler;
import java.lang.ref.WeakReference;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.neoforged.fml.ModList;

/**
 * The blocks of the Create contraptions (trains, elevators, pistons, bearings, carts...) for the third person camera:
 * they are inside an entity, where no ray of the level finds them. The only class that touches Create types.
 */
public final class CreateCompat {

    private static final boolean LOADED = ModList.get().isLoaded("create");
    private static final Vec3 CENTER = new Vec3(0.5, 0.5, 0.5);

    private CreateCompat() {
    }

    public static boolean isLoaded() {
        return LOADED;
    }

    /** The nearest contraption block between the two points, in world coordinates, or null. */
    public static BlockHitResult clipContraptions(Entity viewer, Vec3 from, Vec3 to, float partialTick) {
        BlockHitResult nearest = null;
        for (WeakReference<AbstractContraptionEntity> reference
                : ContraptionHandler.loadedContraptions.get(viewer.level()).values()) {
            AbstractContraptionEntity entity = reference.get();
            if (entity == null || !entity.isAlive() || entity.getContraption() == null) {
                continue;
            }
            BlockHitResult hit = clip(entity, viewer, from, to, partialTick);
            if (hit != null && (nearest == null
                    || hit.getLocation().distanceToSqr(from) < nearest.getLocation().distanceToSqr(from))) {
                nearest = hit;
            }
        }
        return nearest;
    }

    private static BlockHitResult clip(AbstractContraptionEntity entity, Entity viewer, Vec3 from, Vec3 to, float partialTick) {
        boolean sable = SableCompat.isLoaded();
        Vec3 start = sable ? SableCompat.toParent(entity, from, partialTick) : from;
        Vec3 end = sable ? SableCompat.toParent(entity, to, partialTick) : to;
        if (!entity.getBoundingBox().inflate(2.0).intersects(new AABB(start, end))) {
            return null;
        }
        // Where the contraption is drawn, between two ticks. Create's toLocalVector only turns it halfway, not moves it.
        Vec3 anchor = entity.getPrevAnchorVec().lerp(entity.getAnchorVec(), partialTick).add(CENTER);
        Vec3 localStart = entity.reverseRotation(start.subtract(anchor), partialTick).add(CENTER);
        Vec3 localEnd = entity.reverseRotation(end.subtract(anchor), partialTick).add(CENTER);
        Contraption contraption = entity.getContraption();
        CollisionContext context = CollisionContext.of(viewer);
        BlockHitResult hit = BlockGetter.traverseBlocks(localStart, localEnd, contraption, (blocks, pos) -> {
            StructureTemplate.StructureBlockInfo info = blocks.getBlocks().get(pos);
            if (info == null || blocks.isHiddenInPortal(pos)) {
                return null;
            }
            BlockPos held = pos.immutable();
            return info.state().getCollisionShape(blocks.getContraptionWorld(), held, context).clip(localStart, localEnd, held);
        }, blocks -> null);
        if (hit == null) {
            return null;
        }
        Vec3 parent = entity.applyRotation(hit.getLocation().subtract(CENTER), partialTick).add(anchor);
        Vec3 world = sable ? SableCompat.fromParent(entity, parent, partialTick) : parent;
        return new BlockHitResult(world, hit.getDirection(), BlockPos.containing(world), hit.isInside());
    }
}
