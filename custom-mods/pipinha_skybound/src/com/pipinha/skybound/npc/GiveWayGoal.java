package com.pipinha.skybound.npc;

import com.mojang.logging.LogUtils;
import dev.ryanhcode.sable.sublevel.SubLevel;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.animal.horse.Horse;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

/**
 * Respects the space of the players, on land and on a contraption. When a player stops within two blocks of the
 * NPC, it walks away at once and no goal brings it back until the place has been free for some seconds, busy at its
 * trade or at the helm included. It only stays while someone near has a dialog or shop open. Maria on a horse wants
 * more space, five blocks, and gets off to leave. It also leaves the doors and gates it stopped at, player or not.
 */
final class GiveWayGoal extends AboardGoal {
    private static final Logger LOGGER = LogUtils.getLogger();
    static final double SPACE = 2.0;
    static final double MOUNTED_SPACE = 5.0;
    private static final double SPACE_HEIGHT = 2.0;
    // Standing still beside the NPC: within STILL_DISTANCE of the same point for STILL_TICKS. Just enough to tell who
    // stopped from who passes by, even sneaking or changing direction.
    private static final int STILL_TICKS = 5;
    private static final double STILL_DISTANCE = 0.25;
    // How long the NPC stays away (10 seconds), and waits to try again when it could not leave (3 seconds).
    private static final int AVOID_TICKS = 200;
    private static final int RETRY_TICKS = 60;
    // An NPC may cross a doorway, not stay in it: how long it has to be stopped there (1 second), the space around it to
    // keep free, and how long until the next try (10 seconds).
    private static final int DOORWAY_TICKS = 20;
    private static final double DOORWAY_SPACE = 0.5;
    private static final int DOORWAY_RETRY_TICKS = 200;
    // How far someone with a dialog or shop open still holds the NPC, a bit over the reach of a click.
    private static final double TALK_DISTANCE = 5.0;
    // The NPC stops outside the space, not at its border: how much farther it goes, and looks for a spot.
    private static final double ASIDE_MARGIN = 1.0;
    private static final int ASIDE_SEARCH = 4;
    private static final int ASIDE_HEIGHT = 2;
    // How close to the spot counts as having got there.
    private static final double ARRIVED = 1.5;
    // Pathfinding needs the feet on the ground, and who gets off a horse may take a moment to land.
    private static final int LAND_TICKS = 20;

    private final Map<Player, Stay> stays = new WeakHashMap<>();
    private int nextTryTick;
    // Where the NPC is stopped, and since when.
    @Nullable
    private BlockPos stoppedAt;
    private int stoppedSince;
    private int nextDoorwayTick;
    private boolean leaving;
    private boolean walkingAside;
    private boolean landing;
    private int landedBy;
    // Center of the space left to a player, in plot coordinates while on a contraption.
    @Nullable
    private Vec3 avoided;
    @Nullable
    private SubLevel avoidedShip;
    private double avoidedSpace = SPACE;
    private int avoidedUntil;
    // Where the NPC is stepping aside to.
    @Nullable
    private BlockPos asideTo;
    // Where it was sent and did not get to, although there is a path: blinds and the like only stop who walks into them.
    private final Set<BlockPos> failedSpots = new HashSet<>();
    // The last path looked at by keepOutOfDoorways.
    @Nullable
    private Path checkedPath;

    GiveWayGoal(PathfinderMob mob) {
        super(mob);
        this.setFlags(EnumSet.of(Flag.MOVE));
    }

    /** Called every tick, whether this goal is running or not. Who is at the helm may stay in a doorway. */
    void watch(boolean atHelm) {
        SubLevel ship = this.ship();
        if (this.avoided != null && ship != this.avoidedShip) {
            this.avoided = null;
        }
        Deck deck = new Deck(ship, this.mob);
        if (ship == null && !this.walkingAside) {
            this.keepOutOfDoorways(deck);
        }
        Horse mount = RideGoal.mountOf(this.mob);
        double reach = mount == null ? SPACE : MOUNTED_SPACE;
        Vec3 feet = deck.toLocal(mount == null ? this.mob.position() : mount.position());
        boolean contested = this.isPlayerStillNear(deck, feet, reach);
        boolean inDoorway = !atHelm && this.isStoppedInDoorway(deck, mount == null ? this.mob : mount);
        if (this.isDealing(deck, feet)) {
            this.leaving = false;
            if (this.walkingAside) {
                this.avoided = null;
                this.mob.getNavigation().stop();
            }
        } else if (!contested && !inDoorway) {
            this.leaving = false;
        } else if (this.leaving || this.walkingAside || this.mob.tickCount < this.nextTryTick) {
            // Already leaving, or waiting to try again.
        } else if (!contested) {
            if (this.mob.tickCount >= this.nextDoorwayTick) {
                this.nextDoorwayTick = this.mob.tickCount + DOORWAY_RETRY_TICKS;
                this.leaving = true;
                this.avoid(ship, feet);
                this.avoidedSpace = DOORWAY_SPACE;
                LOGGER.info("[npcsAboard] {}: leaving the doorway at {}", this.mob.getName().getString(),
                        BlockPos.containing(feet).toShortString());
            }
        } else {
            this.leaving = true;
            this.avoid(ship, feet);
            this.avoidedSpace = reach;
            LOGGER.info("[npcsAboard] {}: giving way to a player at {}", this.mob.getName().getString(),
                    BlockPos.containing(feet).toShortString());
        }
        if (this.avoided == null) {
            return;
        }
        if (this.isPlayerNear(deck, this.avoided, this.avoidedSpace)) {
            this.avoidedUntil = this.mob.tickCount + AVOID_TICKS;
        } else if (this.mob.tickCount >= this.avoidedUntil) {
            this.avoided = null;
            return;
        }
        // The strolls of EasyNPC know nothing about the avoided space.
        BlockPos target = this.mob.getNavigation().getTargetPos();
        if (!this.walkingAside && !this.mob.getNavigation().isDone() && target != null && this.avoids(target)) {
            this.mob.getNavigation().stop();
        }
    }

    /**
     * A path to a place behind a closed door ends right before the door. The strolls of EasyNPC around a home indoors
     * brought the NPC back to the doorway again and again, so such a path is cut where the doorway begins.
     */
    private void keepOutOfDoorways(Deck deck) {
        Path path = this.mob.getNavigation().getPath();
        if (path == null || path == this.checkedPath) {
            return;
        }
        this.checkedPath = path;
        int kept = path.getNodeCount();
        while (kept > 1 && deck.isDoorway(path.getNodePos(kept - 1))) {
            kept--;
        }
        if (kept < path.getNodeCount()) {
            path.truncateNodes(kept);
        }
    }

    private boolean isStoppedInDoorway(Deck deck, LivingEntity body) {
        BlockPos cell = deck.cellOf(body);
        if (!cell.equals(this.stoppedAt) || !this.mob.getNavigation().isDone()) {
            this.stoppedAt = cell;
            this.stoppedSince = this.mob.tickCount;
        }
        return this.mob.tickCount - this.stoppedSince >= DOORWAY_TICKS && deck.isDoorway(cell);
    }

    /** Leaves a place to the players until it has been free of them for AVOID_TICKS. */
    void avoid(@Nullable SubLevel ship, Vec3 center) {
        this.avoided = center;
        this.avoidedShip = ship;
        this.avoidedSpace = SPACE;
        this.avoidedUntil = this.mob.tickCount + AVOID_TICKS;
    }

    boolean avoids(BlockPos pos) {
        return this.avoided != null && isWithin(Vec3.atBottomCenterOf(pos), this.avoided, this.avoidedSpace);
    }

    /**
     * Whether someone has been standing near the center for STILL_TICKS. Positions are followed on the deck, so who stands
     * on a moving contraption counts as still. The count starts from zero after closing a screen (dialog, shop), and when
     * it is the NPC that comes near.
     */
    private boolean isPlayerStillNear(Deck deck, Vec3 center, double reach) {
        boolean near = false;
        for (Player player : this.mob.level().players()) {
            Vec3 pos = deck.toLocal(player.position());
            Stay stay = this.stays.get(player);
            if (stay == null || player.containerMenu != player.inventoryMenu || !isWithin(pos, center, reach)
                    || pos.subtract(stay.pos()).horizontalDistance() > STILL_DISTANCE) {
                this.stays.put(player, new Stay(pos, this.mob.tickCount));
            } else if (!player.isSpectator() && this.mob.tickCount - stay.since() >= STILL_TICKS) {
                near = true;
            }
        }
        return near;
    }

    /** Whether someone near has a screen open: talking to the NPC or buying from it. */
    private boolean isDealing(Deck deck, Vec3 center) {
        for (Player player : this.mob.level().players()) {
            if (player.containerMenu != player.inventoryMenu
                    && isWithin(deck.toLocal(player.position()), center, TALK_DISTANCE)) {
                return true;
            }
        }
        return false;
    }

    /** Distances are taken on the deck, so a tilted contraption or a player on another floor does not confuse them. */
    boolean isPlayerNear(Deck deck, Vec3 center) {
        return this.isPlayerNear(deck, center, SPACE);
    }

    boolean isPlayerNear(Deck deck, Vec3 center, double reach) {
        for (Player player : this.mob.level().players()) {
            if (!player.isSpectator() && isWithin(deck.toLocal(player.position()), center, reach)) {
                return true;
            }
        }
        return false;
    }

    static boolean isWithin(Vec3 pos, Vec3 center, double distance) {
        Vec3 offset = pos.subtract(center);
        return offset.horizontalDistance() <= distance && Math.abs(offset.y) < SPACE_HEIGHT;
    }

    @Override
    public boolean canUse() {
        if (!this.leaving) {
            return false;
        }
        // One try for each time the space is contested.
        this.leaving = false;
        if (this.mob.isPassenger() && RideGoal.mountOf(this.mob) == null || this.mob.isVehicle()) {
            this.nextTryTick = this.mob.tickCount + RETRY_TICKS;
            return false;
        }
        return this.avoided != null;
    }

    /** Walks from here, not from canUse(): the goal this one interrupts clears the path on its way out. */
    @Override
    public void start() {
        this.walkingAside = true;
        // The ride this goal interrupts ends by itself. Not so one it did not start.
        if (this.mob.isPassenger()) {
            this.mob.stopRiding();
        }
        this.landing = true;
        this.landedBy = this.mob.tickCount + LAND_TICKS;
        this.tick();
    }

    @Override
    public void tick() {
        if (this.landing && this.avoided != null
                && (this.mob.onGround() || this.mob.isInLiquid() || this.mob.tickCount >= this.landedBy)) {
            this.landing = false;
            this.stepAside();
        }
        this.passReachedNode();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    private void stepAside() {
        Deck deck = new Deck(this.avoidedShip, this.mob);
        BlockPos cell = deck.cellOf(this.mob);
        deck.openDoorAt(cell, this.mob);
        List<BlockPos> spots = deck.spotsAround(cell, (int) this.avoidedSpace + ASIDE_SEARCH, ASIDE_HEIGHT, 1);
        spots.removeIf(spot -> this.avoids(spot) || this.isPlayerNear(deck, Vec3.atBottomCenterOf(spot))
                || this.isTaken(deck, spot));
        if (this.failedSpots.containsAll(spots)) {
            this.failedSpots.clear();
        }
        spots.removeAll(this.failedSpots);
        List<BlockPos> clear = new ArrayList<>(spots);
        clear.removeIf(spot -> isWithin(Vec3.atBottomCenterOf(spot), this.avoided, this.avoidedSpace + ASIDE_MARGIN));
        // Steps and the surroundings of a helm are the way of the players: a staircase two blocks below is out of the
        // space, but whoever stops there still blocks it. In a tight room, anything is better than staying.
        if (this.walkToNearest(deck.outOfTheWay(clear, SPACE)) || this.walkToNearest(deck.outOfTheWay(spots, SPACE))
                || this.walkToNearest(clear) || this.walkToNearest(spots)) {
            Path path = this.mob.getNavigation().getPath();
            this.asideTo = path == null ? null : path.getTarget();
            LOGGER.info("[npcsAboard] {}: stepping aside from {} to {}", this.mob.getName().getString(),
                    cell.toShortString(), this.asideTo == null ? "?" : this.asideTo.toShortString());
            return;
        }
        LOGGER.info("[npcsAboard] {}: nowhere to step aside to, {} {}, {} spots out of reach",
                this.mob.getName().getString(), this.avoidedShip == null ? "on land at" : "aboard at",
                cell.toShortString(), spots.size());
    }

    private boolean isTaken(Deck deck, BlockPos spot) {
        AABB body = AABB.ofSize(deck.toWorld(Vec3.atCenterOf(spot)), 0.8, 1.0, 0.8);
        return !this.mob.level().getEntitiesOfClass(LivingEntity.class, body, entity -> entity != this.mob).isEmpty();
    }

    @Override
    public boolean canContinueToUse() {
        return this.avoided != null && (this.landing || !this.mob.getNavigation().isDone())
                && this.ship() == this.avoidedShip;
    }

    @Override
    public void stop() {
        super.stop();
        this.walkingAside = false;
        // Nowhere to go or stopped halfway: without a pause it would search for a path again every tick.
        Deck deck = new Deck(this.ship(), this.mob);
        Vec3 feet = deck.toLocal(this.mob.position());
        if (this.asideTo != null) {
            LOGGER.info("[npcsAboard] {}: stopped stepping aside at {}, sent to {}", this.mob.getName().getString(),
                    deck.cellOf(this.mob).toShortString(), this.asideTo.toShortString());
            if (deck.cellOf(this.mob).closerThan(this.asideTo, ARRIVED)) {
                this.failedSpots.clear();
            } else {
                this.failedSpots.add(this.asideTo);
            }
            this.asideTo = null;
        }
        if (this.avoided != null && isWithin(feet, this.avoided, this.avoidedSpace)) {
            this.nextTryTick = this.mob.tickCount + RETRY_TICKS;
        }
    }

    /** Where a player is, in deck coordinates, and since when. */
    private record Stay(Vec3 pos, int since) {
    }
}
