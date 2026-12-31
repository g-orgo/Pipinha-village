package com.pipinha.skybound.npc;

import com.pipinha.skybound.hull.CreateHull;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.phys.Vec3;

/**
 * The walks of an NPC. The game (with Sable) finds the way on land and on the contraptions of Sable, but the blocks of
 * a Create one are inside an entity, where it finds nothing: there the way is found and followed here.
 */
final class DeckWalk {
    private static final Map<PathfinderMob, DeckWalk> WALKS = new WeakHashMap<>();
    /** Cells looked at in one search. The deck of a long train car has a few hundred. */
    private static final int MAX_CELLS = 1500;
    private static final double REACHED = 0.35;
    /** Not getting to the next cell for this long, something is in the way. */
    private static final int STUCK_TICKS = 40;

    private final PathfinderMob mob;
    @Nullable
    private CreateHull hull;
    private List<BlockPos> cells = List.of();
    private int next;
    private int giveUpTick;

    private DeckWalk(PathfinderMob mob) {
        this.mob = mob;
    }

    static DeckWalk of(PathfinderMob mob) {
        return WALKS.computeIfAbsent(mob, DeckWalk::new);
    }

    boolean isDone() {
        return this.next >= this.cells.size() && this.mob.getNavigation().isDone();
    }

    void stop() {
        this.cells = List.of();
        this.next = 0;
        this.mob.getNavigation().stop();
    }

    /** Where the NPC is going, or null. */
    @Nullable
    BlockPos target() {
        return this.next < this.cells.size() ? this.cells.getLast() : this.mob.getNavigation().getTargetPos();
    }

    /** Goes to whichever of the spots is the least steps away. False when there is no way to any of them. */
    boolean start(CreateHull on, Deck deck, Collection<BlockPos> spots) {
        List<BlockPos> way = findWay(deck, deck.cellOf(this.mob), spots);
        if (way == null) {
            return false;
        }
        this.mob.getNavigation().stop();
        this.hull = on;
        this.cells = way;
        this.next = 0;
        this.giveUpTick = this.mob.tickCount + STUCK_TICKS;
        return true;
    }

    /** Called after every tick of the NPC: what is asked of the move control here is done in the next one. */
    void tick() {
        if (this.next >= this.cells.size()) {
            return;
        }
        if (this.hull == null || this.hull.isRemoved() || this.mob.isPassenger() || this.mob.tickCount > this.giveUpTick) {
            this.stop();
            return;
        }
        Vec3 stand = this.hull.pose().transformPosition(Vec3.atBottomCenterOf(this.cells.get(this.next)));
        Vec3 offset = stand.subtract(this.mob.position());
        if (offset.horizontalDistance() <= REACHED && Math.abs(offset.y) < 1.0) {
            this.next++;
            this.giveUpTick = this.mob.tickCount + STUCK_TICKS;
            return;
        }
        this.mob.getMoveControl().setWantedPosition(stand.x, stand.y, stand.z, AboardGoal.SPEED);
    }

    /** Breadth first, so the first spot met is the nearest one. */
    @Nullable
    private static List<BlockPos> findWay(Deck deck, BlockPos from, Collection<BlockPos> spots) {
        Map<BlockPos, BlockPos> cameFrom = new HashMap<>();
        Deque<BlockPos> open = new ArrayDeque<>();
        cameFrom.put(from, from);
        open.add(from);
        while (!open.isEmpty() && cameFrom.size() < MAX_CELLS) {
            BlockPos cell = open.poll();
            if (spots.contains(cell)) {
                List<BlockPos> way = new ArrayList<>();
                for (BlockPos step = cell; !step.equals(from); step = cameFrom.get(step)) {
                    way.add(step);
                }
                Collections.reverse(way);
                return way;
            }
            for (Direction side : Direction.Plane.HORIZONTAL) {
                BlockPos beside = cell.relative(side);
                for (BlockPos step : new BlockPos[] {beside, beside.above(), beside.below()}) {
                    if (deck.canStep(cell, step)) {
                        if (cameFrom.putIfAbsent(step, cell) == null) {
                            open.add(step);
                        }
                        break;
                    }
                }
            }
        }
        return null;
    }
}
