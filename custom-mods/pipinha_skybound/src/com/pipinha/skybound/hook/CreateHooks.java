package com.pipinha.skybound.hook;

import com.oe.rehooked.entities.hook.HookEntity;
import com.pipinha.skybound.hull.CreateDecks;
import com.simibubi.create.content.contraptions.AbstractContraptionEntity;
import com.simibubi.create.content.contraptions.Contraption;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.sublevel.SubLevel;
import java.util.Collection;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

/**
 * ReHooked hooks on Create contraptions (trains, elevators, pistons, bearings, carts...). Their blocks are
 * inside an entity, where no ray of the level finds them. "Parent" is the space the entity lives in: the
 * world or, for a contraption mounted on a Sable one, the plot of the latter.
 */
public final class CreateHooks {
    /** How old, in ticks, a contraption may be to still count as the one that has just taken a block. */
    private static final int JUST_ASSEMBLED = 5;

    private CreateHooks() {
    }

    @Nullable
    public static SubLevel shipOf(AbstractContraptionEntity contraption) {
        SubLevel ship = Sable.HELPER.getContaining((Entity) contraption);
        return ship == null || ship.isRemoved() ? null : ship;
    }

    /** The nearest of the given hit and the contraptions between the two points, all in the world. */
    public static BlockHitResult nearest(Entity entity, Vec3 from, Vec3 to, BlockHitResult hit) {
        BlockHitResult best = hit;
        double bestDistance = hit.getLocation().distanceToSqr(from);
        for (AbstractContraptionEntity contraption : CreateDecks.loaded(entity.level())) {
            CreateHit found = clip(contraption, entity, from, to);
            if (found == null) {
                continue;
            }
            double distance = found.getLocation().distanceToSqr(from);
            if (distance < bestDistance || distance == bestDistance && best == hit) {
                best = found;
                bestDistance = distance;
            }
        }
        return best;
    }

    @Nullable
    private static CreateHit clip(AbstractContraptionEntity entity, Entity shooter, Vec3 from, Vec3 to) {
        SubLevel ship = shipOf(entity);
        Vec3 parentFrom = ship == null ? from : ship.logicalPose().transformPositionInverse(from);
        Vec3 parentTo = ship == null ? to : ship.logicalPose().transformPositionInverse(to);
        if (!entity.getBoundingBox().inflate(4.0).intersects(new AABB(parentFrom, parentTo))) {
            return null;
        }
        Contraption contraption = entity.getContraption();
        Vec3 localFrom = entity.toLocalVector(parentFrom, 1.0F);
        Vec3 localTo = entity.toLocalVector(parentTo, 1.0F);
        BlockHitResult hit = BlockGetter.traverseBlocks(localFrom, localTo, contraption, (blocks, pos) -> {
            StructureTemplate.StructureBlockInfo info = blocks.getBlocks().get(pos);
            if (info == null || blocks.isHiddenInPortal(pos)) {
                return null;
            }
            BlockPos held = pos.immutable();
            return info.state().getCollisionShape(blocks.getContraptionWorld(), held, CollisionContext.of(shooter))
                    .clip(localFrom, localTo, held);
        }, blocks -> null);
        return hit == null ? null : new CreateHit(toWorld(entity, ship, hit.getLocation()), hit.getDirection(),
                entity, hit.getBlockPos());
    }

    /** A point of the contraption, of the ship or of both, in the world. */
    public static Vec3 toWorld(@Nullable AbstractContraptionEntity contraption, @Nullable SubLevel ship, Vec3 point) {
        Vec3 parent = contraption == null ? point : contraption.toGlobalVector(point, 1.0F);
        return ship == null ? parent : ship.logicalPose().transformPosition(parent);
    }

    public static BlockState stateAt(AbstractContraptionEntity contraption, BlockPos localPos) {
        StructureTemplate.StructureBlockInfo info = contraption.getContraption().getBlocks().get(localPos);
        return info == null ? Blocks.AIR.defaultBlockState() : info.state();
    }

    /** The contraption that has just been assembled out of the block at this position, or null. */
    @Nullable
    public static AbstractContraptionEntity assembledFrom(Level level, BlockPos pos) {
        for (AbstractContraptionEntity entity : CreateDecks.loaded(level)) {
            BlockPos anchor = entity.getContraption().anchor;
            if (entity.tickCount <= JUST_ASSEMBLED && anchor != null
                    && !stateAt(entity, pos.subtract(anchor)).isAir()) {
                return entity;
            }
        }
        return null;
    }

    /** The contraption that holds every pulling hook, or null when there is none or they are split. */
    @Nullable
    public static AbstractContraptionEntity common(Collection<HookEntity> hooks) {
        AbstractContraptionEntity common = null;
        for (HookEntity hook : hooks) {
            if (hook.getState() != HookEntity.State.PULLING) {
                continue;
            }
            AbstractContraptionEntity contraption = ((ShipHook) hook).pipinha$contraption();
            if (contraption == null || common != null && common != contraption) {
                return null;
            }
            common = contraption;
        }
        return common;
    }
}
