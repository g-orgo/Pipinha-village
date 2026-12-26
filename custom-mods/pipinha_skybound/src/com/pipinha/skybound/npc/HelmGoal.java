package com.pipinha.skybound.npc;

import com.mojang.logging.LogUtils;
import dev.ryanhcode.sable.sublevel.SubLevel;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

/**
 * Haruna's place on a contraption with a helm: in front of it, facing it, as if she were steering. It comes before
 * anything else she does aboard, open edge included. She does not go to a helm with a player beside it, but once there
 * she stays, unless the player stops in her very place: see GiveWayGoal.
 */
final class HelmGoal extends AboardGoal {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String HARUNA = "fisher";
    private static final String PLAYER_NEAR = "the helm is left to a player";
    private static final int SEARCH_INTERVAL_TICKS = 40;
    private static final int GIVE_UP_TICKS = 200;
    private static final double BESIDE = 2.5;
    private static final double NEAR = 1.2;
    private static final double CENTERED = 0.25;

    private final GiveWayGoal space;
    @Nullable
    private SubLevel helmShip;
    private BlockPos helm = BlockPos.ZERO;
    private BlockPos spot = BlockPos.ZERO;
    private int nextSearchTick;
    private int nextWalkTick;
    private boolean lost;
    @Nullable
    private Station hands;
    private String status = "";

    HelmGoal(PathfinderMob mob, GiveWayGoal space) {
        super(mob);
        this.space = space;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (this.mob.tickCount < this.nextSearchTick) {
            return false;
        }
        this.nextSearchTick = this.mob.tickCount + SEARCH_INTERVAL_TICKS;
        SubLevel ship = this.isHaruna() ? this.ship() : null;
        return ship != null && this.findHelm(ship);
    }

    private boolean isHaruna() {
        return HARUNA.equals(NpcsAboard.villagerId(this.mob));
    }

    /** Haruna in the place of the pilot or right beside it. */
    boolean isBesideHelm() {
        SubLevel ship = this.isHaruna() ? this.ship() : null;
        if (ship == null) {
            return false;
        }
        Deck deck = new Deck(ship, this.mob);
        BlockPos cell = deck.cellOf(this.mob);
        return deck.helms().stream().map(deck::pilotSpot)
                .anyMatch(pilotSpot -> pilotSpot != null && pilotSpot.closerThan(cell, BESIDE));
    }

    private boolean findHelm(SubLevel ship) {
        Deck deck = new Deck(ship, this.mob);
        BlockPos cell = deck.cellOf(this.mob);
        List<BlockPos> helms = deck.helms();
        helms.sort(Comparator.comparingDouble(cell::distSqr));
        String problem = "no helm on this contraption";
        for (BlockPos candidate : helms) {
            BlockPos pilotSpot = deck.pilotSpot(candidate);
            if (pilotSpot == null) {
                problem = "no floor for the pilot of the helm at " + candidate.toShortString();
                continue;
            }
            boolean arrived = pilotSpot.equals(cell);
            // At the helm already, a player beside her does not matter.
            if (!arrived && this.space.isPlayerNear(deck, Vec3.atBottomCenterOf(pilotSpot))) {
                this.space.avoid(ship, Vec3.atBottomCenterOf(pilotSpot));
            }
            if (this.space.avoids(pilotSpot)) {
                problem = PLAYER_NEAR;
                continue;
            }
            if (!arrived && !this.walkTo(pilotSpot)) {
                problem = "no way from " + cell.toShortString() + " to " + pilotSpot.toShortString();
                continue;
            }
            this.helmShip = ship;
            this.helm = candidate;
            this.spot = pilotSpot;
            this.report("going to the helm at " + candidate.toShortString());
            return true;
        }
        this.report(problem);
        return false;
    }

    /** Logs what she is doing about the helm, only when it changes. */
    private void report(String newStatus) {
        if (!newStatus.equals(this.status)) {
            this.status = newStatus;
            LOGGER.info("[npcsAboard] Haruna: {}", newStatus);
        }
    }

    @Override
    public void start() {
        this.lost = false;
        // The goal this one interrupts clears the path found in canUse, so tick() walks right away.
        this.nextWalkTick = this.mob.tickCount;
    }

    @Override
    public boolean canContinueToUse() {
        return !this.lost && this.ship() != null && this.ship() == this.helmShip;
    }

    @Override
    public void stop() {
        super.stop();
        this.helmShip = null;
        this.hands = null;
    }

    /** Her hands on the helm, or null while she is not standing at it. */
    @Nullable
    Station station() {
        return this.hands;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        SubLevel ship = this.helmShip;
        if (ship == null) {
            return;
        }
        Deck deck = new Deck(ship, this.mob);
        if (this.mob.tickCount % 20 == 0 && !this.spot.equals(deck.pilotSpot(this.helm))) {
            this.lost = true; // moved, broken or boxed in: search again
            return;
        }
        if (this.space.avoids(this.spot)) {
            this.lost = true;
            return;
        }
        if (!this.mob.getNavigation().isDone()) {
            this.hands = null;
            return;
        }

        Vec3 station = Vec3.atBottomCenterOf(this.spot);
        double distance = deck.toLocal(this.mob.position()).subtract(station).horizontalDistance();
        if (distance > NEAR) {
            this.hands = null;
            if (this.mob.tickCount >= this.nextWalkTick) {
                this.nextWalkTick = this.mob.tickCount + SEARCH_INTERVAL_TICKS;
                if (!this.walkTo(this.spot)) {
                    this.lost = true;
                    this.nextSearchTick = this.mob.tickCount + GIVE_UP_TICKS;
                }
            }
            return;
        }

        Vec3 stand = deck.toWorld(station);
        if (distance > CENTERED) {
            this.mob.getMoveControl().setWantedPosition(stand.x, this.mob.getY(), stand.z, SPEED);
            return;
        }
        this.report("at the helm");
        BlockState helmState = deck.stateAt(this.helm);
        if (this.hands == null && helmState != null) {
            this.hands = Station.atHelm(helmState, this.helm, deck.toLocal(this.mob.position()).y);
        }
        Vec3 wheel = deck.toWorld(Vec3.atBottomCenterOf(this.helm));
        float yaw = (float) (Mth.atan2(wheel.z - stand.z, wheel.x - stand.x) * Mth.RAD_TO_DEG) - 90.0F;
        this.mob.setYRot(yaw);
        this.mob.setYBodyRot(yaw);
        this.mob.getLookControl().setLookAt(wheel.x, this.mob.getEyeY(), wheel.z);
    }
}
