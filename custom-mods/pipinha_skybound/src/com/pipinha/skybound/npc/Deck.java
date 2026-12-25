package com.pipinha.skybound.npc;

import dev.ryanhcode.sable.companion.math.BoundingBox3ic;
import dev.ryanhcode.sable.sublevel.SubLevel;
import dev.ryanhcode.sable.sublevel.plot.LevelPlot;
import dev.ryanhcode.sable.sublevel.plot.PlotChunkHolder;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.PathfindingContext;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import net.minecraft.world.phys.Vec3;

/**
 * The blocks around an NPC as it sees them: those of a Sable contraption, with every BlockPos in plot coordinates, or
 * those of the world when the contraption is null.
 */
final class Deck {
    // How many blocks are searched for something to stand on (or lean against) beside a spot, from the feet down.
    private static final int FALL_DEPTH = 4;

    // Whether the block's "facing" points at the pilot. The wheel faces who placed it, the walker controls look ahead.
    private static final Map<ResourceLocation, Boolean> HELMS = Map.of(
            ResourceLocation.fromNamespaceAndPath("simulated", "steering_wheel"), true,
            ResourceLocation.fromNamespaceAndPath("let_it_walk", "pilot_controls"), false);

    @Nullable
    private final SubLevel ship;
    @Nullable
    private final LevelPlot plot;
    private final Level level;
    private final PathfindingContext context;

    Deck(@Nullable SubLevel ship, Mob mob) {
        this.ship = ship;
        this.plot = ship == null ? null : ship.getPlot();
        this.level = mob.level();
        this.context = new PathfindingContext(mob.level(), mob);
    }

    Vec3 toWorld(Vec3 local) {
        return this.ship == null ? local : this.ship.logicalPose().transformPosition(local);
    }

    Vec3 toLocal(Vec3 world) {
        return this.ship == null ? world : this.ship.logicalPose().transformPositionInverse(world);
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
        LevelChunk chunk = this.chunkAt(new ChunkPos(pos));
        return chunk == null ? null : chunk.getBlockState(pos);
    }

    boolean canStand(BlockPos pos) {
        return this.stateAt(pos) != null
                && WalkNodeEvaluator.getPathTypeStatic(this.context, pos.mutable()) == PathType.WALKABLE;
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

    /** Spots around a cell with fewer open sides than the limit, clipped to the contraption when there is one. */
    List<BlockPos> spotsAround(BlockPos center, int radius, int height, int openSidesLimit) {
        List<BlockPos> spots = new ArrayList<>();
        BlockPos first = center.offset(-radius, -height, -radius);
        BlockPos last = center.offset(radius, height, radius);
        if (this.plot != null) {
            BoundingBox3ic box = this.plot.getBoundingBox();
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
            if (this.canStand(pos) && this.openSides(pos) < openSidesLimit) {
                spots.add(pos.immutable());
            }
        }
        return spots;
    }

    List<BlockPos> helms() {
        List<BlockPos> helms = new ArrayList<>();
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
