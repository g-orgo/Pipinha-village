package com.pipinha.skybound.npc;

import com.pipinha.skybound.hull.CreateHull;
import com.pipinha.skybound.hull.Hull;
import com.pipinha.skybound.hull.SableHull;
import com.pipinha.skybound.hull.mixin.EntityLevelAccessor;
import dev.ryanhcode.sable.companion.math.BoundingBox3ic;
import dev.ryanhcode.sable.sublevel.plot.LevelPlot;
import dev.ryanhcode.sable.sublevel.plot.PlotChunkHolder;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.PathfindingContext;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import net.minecraft.world.phys.Vec3;

/**
 * The blocks around an NPC as it sees them: those of a contraption, of Sable or of Create, with every BlockPos in its
 * local coordinates, or those of the world when the contraption is null.
 */
final class Deck {
    // How many blocks are searched for something to stand on (or lean against) beside a spot, from the feet down.
    private static final int FALL_DEPTH = 4;
    // How many blocks below the feet still count as the floor someone is on.
    static final int FLOOR_DEPTH = 2;

    // Whether the block's "facing" points at the pilot. The wheel faces who placed it, the walker controls look ahead.
    private static final Map<ResourceLocation, Boolean> HELMS = Map.of(
            ResourceLocation.fromNamespaceAndPath("simulated", "steering_wheel"), true,
            ResourceLocation.fromNamespaceAndPath("let_it_walk", "pilot_controls"), false,
            ResourceLocation.fromNamespaceAndPath("create", "controls"), true);

    // The doors of Dramatic Doors are neither DoorBlock nor in the tag of the game.
    private static final TagKey<Block> SHORT_DOORS = doorTag("short_doors");
    private static final TagKey<Block> TALL_DOORS = doorTag("tall_doors");
    // The same goes for the picket gates of Cluttered.
    private static final Set<ResourceLocation> PICKET_GATES = Set.of(
            ResourceLocation.fromNamespaceAndPath("cluttered", "chalcedony_picket_fence_gate"),
            ResourceLocation.fromNamespaceAndPath("cluttered", "deep_chalcedony_picket_fence_gate"),
            ResourceLocation.fromNamespaceAndPath("cluttered", "marble_picket_fence_gate"),
            ResourceLocation.fromNamespaceAndPath("cluttered", "wooden_picket_fence_gate"));

    @Nullable
    private final Hull ship;
    // The same as ship when it is one of Create.
    @Nullable
    private final CreateHull create;
    @Nullable
    private final LevelPlot plot;
    private final Level level;
    private final PathfindingContext context;

    Deck(@Nullable Hull ship, Mob mob) {
        this.ship = ship;
        this.create = ship instanceof CreateHull hull ? hull : null;
        this.plot = ship instanceof SableHull hull ? hull.ship().getPlot() : null;
        this.level = ship == null ? mob.level() : ship.blocks(mob.level());
        if (this.create == null) {
            this.context = new PathfindingContext(this.level, mob);
        } else {
            // The context takes the cache of the level of the mob, which nobody tells when a door of the contraption opens.
            Level home = mob.level();
            EntityLevelAccessor body = (EntityLevelAccessor) mob;
            body.pipinha$setLevelField(this.level);
            try {
                this.context = new PathfindingContext(this.level, mob);
            } finally {
                body.pipinha$setLevelField(home);
            }
        }
    }

    private static TagKey<Block> doorTag(String name) {
        return TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath("dramaticdoors", name));
    }

    Vec3 toWorld(Vec3 local) {
        return this.ship == null ? local : this.ship.pose().transformPosition(local);
    }

    Vec3 toLocal(Vec3 world) {
        return this.ship == null ? world : this.ship.pose().transformPositionInverse(world);
    }

    /** The cell the feet are in. Half a block up, so slabs and carpets give the cell above them, as pathfinding does. */
    BlockPos cellOf(Entity entity) {
        return BlockPos.containing(this.toLocal(entity.position()).add(0.0, 0.55, 0.0));
    }

    /** Null where there is no chunk. Never loads one. */
    @Nullable
    private LevelChunk chunkAt(ChunkPos pos) {
        if (this.plot != null) {
            return this.plot.getChunk(this.plot.toLocal(pos));
        }
        return this.level.getChunkSource().getChunkNow(pos.x, pos.z);
    }

    @Nullable
    BlockState stateAt(BlockPos pos) {
        if (this.create != null) {
            return this.level.getBlockState(pos);
        }
        LevelChunk chunk = this.chunkAt(new ChunkPos(pos));
        return chunk == null ? null : chunk.getBlockState(pos);
    }

    /** Whether there is a block to stand on right under the feet, given in world coordinates. */
    boolean hasFloorUnder(Vec3 feet) {
        Vec3 local = this.toLocal(feet);
        for (int down = 0; down < FLOOR_DEPTH; down++) {
            BlockPos pos = BlockPos.containing(local.x, local.y - 0.1 - down, local.z);
            BlockState state = this.stateAt(pos);
            if (state != null && !state.getCollisionShape(this.level, pos).isEmpty()) {
                return true;
            }
        }
        return false;
    }

    boolean canStand(BlockPos pos) {
        return this.stateAt(pos) != null
                && WalkNodeEvaluator.getPathTypeStatic(this.context, pos.mutable()) == PathType.WALKABLE;
    }

    /** Whether who is in one cell of a Create contraption can walk to the one beside it, at most a block up or down. */
    boolean canStep(BlockPos from, BlockPos to) {
        PathType type = WalkNodeEvaluator.getPathTypeStatic(this.context, to.mutable());
        if (type != PathType.WALKABLE && type != PathType.DOOR_OPEN || !this.isFree(to.above())) {
            return false;
        }
        // The head of who goes up or down passes over the higher of the two cells.
        return to.getY() == from.getY() || this.isFree((to.getY() > from.getY() ? from : to).above(2));
    }

    private boolean isFree(BlockPos pos) {
        BlockState state = this.stateAt(pos);
        return state != null && (state.getCollisionShape(this.level, pos).isEmpty() || isDoor(state));
    }

    /** Same as canStand, the shore included: pathfinding gives the cells beside water a type of their own. */
    boolean canStandOnShore(BlockPos pos) {
        if (this.stateAt(pos) == null) {
            return false;
        }
        PathType type = WalkNodeEvaluator.getPathTypeStatic(this.context, pos.mutable());
        return type == PathType.WALKABLE || type == PathType.WATER_BORDER;
    }

    /** Blocks around a cell that match. Whole chunk sections without any are skipped, so a wide search stays cheap. */
    List<BlockPos> findBlocks(BlockPos center, int radius, int height, Predicate<BlockState> filter) {
        List<BlockPos> found = new ArrayList<>();
        if (this.create != null) {
            this.create.eachBlock((pos, state) -> {
                if (Math.abs(pos.getX() - center.getX()) <= radius && Math.abs(pos.getZ() - center.getZ()) <= radius
                        && Math.abs(pos.getY() - center.getY()) <= height && filter.test(state)) {
                    found.add(pos);
                }
            });
            return found;
        }
        ChunkPos first = new ChunkPos(center.offset(-radius, 0, -radius));
        ChunkPos last = new ChunkPos(center.offset(radius, 0, radius));
        ChunkPos.rangeClosed(first, last).forEach(chunkPos -> {
            LevelChunk chunk = this.chunkAt(chunkPos);
            if (chunk == null) {
                return;
            }
            int bottom = Math.max(center.getY() - height, chunk.getMinBuildHeight());
            int top = Math.min(center.getY() + height, chunk.getMaxBuildHeight() - 1);
            for (int y = bottom; y <= top; y = (y | 15) + 1) {
                LevelChunkSection section = chunk.getSection(chunk.getSectionIndex(y));
                if (section.hasOnlyAir() || !section.maybeHas(filter)) {
                    continue;
                }
                for (BlockPos pos : BlockPos.betweenClosed(
                        Math.max(center.getX() - radius, chunkPos.getMinBlockX()), y,
                        Math.max(center.getZ() - radius, chunkPos.getMinBlockZ()),
                        Math.min(center.getX() + radius, chunkPos.getMaxBlockX()), Math.min(top, y | 15),
                        Math.min(center.getZ() + radius, chunkPos.getMaxBlockZ()))) {
                    if (filter.test(section.getBlockState(pos.getX() & 15, pos.getY() & 15, pos.getZ() & 15))) {
                        found.add(pos.immutable());
                    }
                }
            }
        });
        return found;
    }

    /** Sides (0 to 4) with neither floor nor a fence or wall, where the NPC could fall off. */
    int openSides(BlockPos pos) {
        int open = 0;
        for (Direction side : Direction.Plane.HORIZONTAL) {
            if (this.isDrop(pos.relative(side))) {
                open++;
            }
        }
        return open;
    }

    private boolean isDrop(BlockPos beside) {
        for (int down = 0; down < FALL_DEPTH; down++) {
            BlockPos pos = beside.below(down);
            BlockState state = this.stateAt(pos);
            if (state != null && (state.getFluidState().is(FluidTags.WATER)
                    || !state.getCollisionShape(this.level, pos).isEmpty())) {
                return false;
            }
        }
        return true;
    }

    /** Whether who stands here is in the way of a door or gate, open or closed: in it, or right before or behind it. */
    boolean isDoorway(BlockPos pos) {
        if (isDoor(this.stateAt(pos))) {
            return true;
        }
        for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockPos beside = pos.relative(side);
            // One up as well, for a door at the top of a step.
            if (this.isDoorAcross(beside, side) || this.isDoorAcross(beside.above(), side)) {
                return true;
            }
        }
        return false;
    }

    /** Opens the closed door someone is standing in, when a hand can open it. Its panel would keep them there. */
    void openDoorAt(BlockPos pos, LivingEntity who) {
        BlockState state = this.stateAt(pos);
        // Create opens the doors of its contraptions by itself.
        if (this.create == null && state != null && state.getBlock() instanceof DoorBlock door && door.type().canOpenByHand()
                && !door.isOpen(state)) {
            door.setOpen(who, this.level, state, pos, true);
        }
    }

    /** Whether there is a door here that is crossed in this direction. Beside its hinges nobody is in the way. */
    private boolean isDoorAcross(BlockPos pos, Direction side) {
        BlockState state = this.stateAt(pos);
        return isDoor(state) && state.getOptionalValue(BlockStateProperties.HORIZONTAL_FACING)
                .map(facing -> facing.getAxis() == side.getAxis()).orElse(true);
    }

    private static boolean isDoor(@Nullable BlockState state) {
        return state != null && (state.getBlock() instanceof DoorBlock || state.getBlock() instanceof FenceGateBlock
                || state.is(BlockTags.DOORS) || state.is(BlockTags.FENCE_GATES)
                || state.is(SHORT_DOORS) || state.is(TALL_DOORS)
                || PICKET_GATES.contains(BuiltInRegistries.BLOCK.getKey(state.getBlock())));
    }

    /** Spots out of the way of doors around a cell with fewer open sides than the limit, clipped to the contraption when there is one. */
    List<BlockPos> spotsAround(BlockPos center, int radius, int height, int openSidesLimit) {
        List<BlockPos> spots = new ArrayList<>();
        BlockPos first = center.offset(-radius, -height, -radius);
        BlockPos last = center.offset(radius, height, radius);
        if (this.ship != null) {
            BoundingBox3ic box = this.create != null ? this.create.blockBounds() : this.plot.getBoundingBox();
            if (box == null) {
                return spots;
            }
            first = new BlockPos(Math.max(first.getX(), box.minX()), Math.max(first.getY(), box.minY()),
                    Math.max(first.getZ(), box.minZ()));
            last = new BlockPos(Math.min(last.getX(), box.maxX()), Math.min(last.getY(), box.maxY() + 1),
                    Math.min(last.getZ(), box.maxZ()));
            // betweenClosed() would swap the corners of an empty area.
            if (first.getX() > last.getX() || first.getY() > last.getY() || first.getZ() > last.getZ()) {
                return spots;
            }
        }
        for (BlockPos pos : BlockPos.betweenClosed(first, last)) {
            if (this.canStand(pos) && this.openSides(pos) < openSidesLimit && !this.isDoorway(pos)) {
                spots.add(pos.immutable());
            }
        }
        return spots;
    }

    /**
     * The spots where who stays does not block the players: neither on a step (a staircase, the top of a railing, of a
     * piece of furniture or of the helm itself) nor in the space of the pilot of a helm.
     */
    List<BlockPos> outOfTheWay(List<BlockPos> spots, double helmSpace) {
        List<Vec3> pilots = new ArrayList<>();
        for (BlockPos helm : this.helms()) {
            BlockPos pilot = this.pilotSpot(helm);
            if (pilot != null) {
                pilots.add(Vec3.atBottomCenterOf(pilot));
            }
        }
        List<BlockPos> free = new ArrayList<>(spots);
        free.removeIf(spot -> this.isStep(spot) || pilots.stream()
                .anyMatch(pilot -> GiveWayGoal.isWithin(Vec3.atBottomCenterOf(spot), pilot, helmSpace)));
        return free;
    }

    /** Whether the way goes one block down right beside this spot. */
    private boolean isStep(BlockPos pos) {
        for (Direction side : Direction.Plane.HORIZONTAL) {
            if (this.canStand(pos.relative(side).below())) {
                return true;
            }
        }
        return false;
    }

    List<BlockPos> helms() {
        List<BlockPos> helms = new ArrayList<>();
        if (this.create != null) {
            this.create.eachBlock((pos, state) -> {
                if (this.pilotSide(pos) != null) {
                    helms.add(pos);
                }
            });
            return helms;
        }
        if (this.plot == null) {
            return helms;
        }
        for (PlotChunkHolder holder : this.plot.getLoadedChunks()) {
            for (BlockPos pos : holder.getChunk().getBlockEntities().keySet()) {
                if (this.pilotSide(pos) != null) {
                    helms.add(pos.immutable());
                }
            }
        }
        return helms;
    }

    /** Side of the helm the pilot stands on, or null when the block is not a helm. */
    @Nullable
    private Direction pilotSide(BlockPos pos) {
        BlockState state = this.stateAt(pos);
        if (state == null) {
            return null;
        }
        Boolean facesPilot = HELMS.get(BuiltInRegistries.BLOCK.getKey(state.getBlock()));
        if (facesPilot == null) {
            return null;
        }
        Direction facing = state.getOptionalValue(BlockStateProperties.HORIZONTAL_FACING)
                .or(() -> state.getOptionalValue(BlockStateProperties.FACING)).orElse(null);
        return facing == null || facesPilot ? facing : facing.getOpposite();
    }

    /** Where the pilot of this helm stands, or null when the helm is gone or there is no floor for it. */
    @Nullable
    BlockPos pilotSpot(BlockPos helm) {
        Direction side = this.pilotSide(helm);
        if (side == null) {
            return null;
        }
        // Same level first, then lower (helm on a pedestal or hanging) and one step up.
        for (int dy : new int[] {0, -1, -2, 1}) {
            BlockPos spot = helm.relative(side).above(dy);
            if (this.canStand(spot)) {
                return spot;
            }
        }
        return null;
    }
}
