package com.pipinha.skybound.npc;

import de.markusbordihn.easynpc.entity.easynpc.EasyNPC;
import de.markusbordihn.easynpc.entity.easynpc.data.NavigationDataCapable;
import dev.ryanhcode.sable.sublevel.SubLevel;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.phys.Vec3;

/**
 * Replaces the stroll and the walk home of an NPC while it is on a contraption. Those aim at world positions
 * that the contraption leaves behind, and end with the NPC parked at the rim. Here it only stops where every
 * side has floor, a fence or a wall; the path itself may follow an open edge.
 */
final class DeckStrollGoal extends AboardGoal {
    private static final int CHECK_INTERVAL_TICKS = 10;
    // One stroll every 240 ticks on average, like the land stroll of EasyNPC.
    private static final int STROLL_CHANCE = 24;
    private static final int RETRY_TICKS = 60;
    private static final int RADIUS = 10;
    private static final int HEIGHT = 3;
    private static final int MAX_HOME_DISTANCE = 32;
    private static final int NEAREST_TRIES = 4;
    private static final int RANDOM_TRIES = 4;

    private final EasyNPC<?> npc;
    private final GiveWayGoal space;
    @Nullable
    private SubLevel anchorShip;
    private BlockPos anchor = BlockPos.ZERO;
    private int nextCheckTick;
    private int nextRefugeTick;

    DeckStrollGoal(EasyNPC<?> npc, PathfinderMob mob, GiveWayGoal space) {
        super(mob);
        this.npc = npc;
        this.space = space;
        this.setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        return this.ship() != null;
    }

    @Override
    public void tick() {
        this.passReachedNode();
        if (this.mob.tickCount < this.nextCheckTick || !this.mob.getNavigation().isDone()) {
            return;
        }
        this.nextCheckTick = this.mob.tickCount + CHECK_INTERVAL_TICKS;
        SubLevel ship = this.ship();
        if (ship == null) {
            return;
        }
        Deck deck = new Deck(ship, this.mob);
        BlockPos cell = deck.cellOf(this.mob);
        if (ship != this.anchorShip) {
            this.anchorShip = ship;
            this.anchor = this.findAnchor(deck, cell);
        }

        int openSides = deck.openSides(cell);
        if (openSides > 0) {
            if (this.mob.tickCount >= this.nextRefugeTick) {
                this.nextRefugeTick = this.mob.tickCount + RETRY_TICKS;
                this.leaveEdge(deck, cell, openSides);
            }
        } else if (this.mob.getRandom().nextInt(STROLL_CHANCE) == 0) {
            this.walkToRandom(deck.outOfTheWay(deck.spotsAround(this.anchor, RADIUS, HEIGHT, 1), GiveWayGoal.SPACE));
        }
    }

    /** Strolls stay around the home when it is on this contraption, or else around where the NPC came aboard. */
    private BlockPos findAnchor(Deck deck, BlockPos cell) {
        NavigationDataCapable<?> navigation = this.npc.getEasyNPCNavigationData();
        if (navigation == null || !navigation.hasHomePosition()) {
            return cell;
        }
        BlockPos home = BlockPos.containing(deck.toLocal(Vec3.atCenterOf(navigation.getHomePosition())));
        return home.closerThan(cell, MAX_HOME_DISTANCE) && !deck.spotsAround(home, 1, 1, 1).isEmpty() ? home : cell;
    }

    /** Goes to the nearest covered spot, or on a tiny contraption to the least open one. */
    private void leaveEdge(Deck deck, BlockPos cell, int openSides) {
        List<BlockPos> spots = deck.spotsAround(cell, RADIUS, HEIGHT, 1);
        for (int limit = 2; spots.isEmpty() && limit <= openSides; limit++) {
            spots = deck.spotsAround(cell, RADIUS, HEIGHT, limit);
        }
        spots.removeIf(this.space::avoids);
        spots.sort(Comparator.comparingDouble(cell::distSqr));
        for (BlockPos spot : spots.subList(0, Math.min(NEAREST_TRIES, spots.size()))) {
            if (this.walkTo(spot)) {
                return;
            }
        }
        // The nearest ones may be out of reach (a roof, another room).
        this.walkToRandom(spots);
    }

    private void walkToRandom(List<BlockPos> spots) {
        spots.removeIf(this.space::avoids);
        for (int i = 0; i < RANDOM_TRIES && !spots.isEmpty(); i++) {
            if (this.walkTo(spots.get(this.mob.getRandom().nextInt(spots.size())))) {
                return;
            }
        }
    }
}
