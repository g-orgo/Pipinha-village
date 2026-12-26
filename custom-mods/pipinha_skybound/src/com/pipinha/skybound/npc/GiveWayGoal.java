package com.pipinha.skybound.npc;

import com.mojang.logging.LogUtils;
import dev.ryanhcode.sable.sublevel.SubLevel;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.BooleanSupplier;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.animal.horse.Horse;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

/**
 * Respects the space of the players, on land and on a contraption. When a player stops within two blocks of the
 * NPC, it walks away at once and no goal brings it back until the place has been free for some seconds. It stays
 * where it is beside the blocks of its trade or at the helm, unless the player stops in its very place, and while
 * someone near has a dialog or shop open. Maria on a horse wants more space, five blocks, and gets off to leave.
 */
final class GiveWayGoal extends AboardGoal {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final double SPACE = 2.0;
    static final double MOUNTED_SPACE = 5.0;
    private static final double SPACE_HEIGHT = 2.0;
    // In the place of the NPC, one inside the other: the bodies are 0.6 wide, plus a little for who is off center.
    private static final double SAME_PLACE = 0.75;
    // Standing still beside the NPC: within STILL_DISTANCE of the same point for STILL_TICKS. Just enough to tell who
    // stopped from who passes by, even sneaking or changing direction.
    private static final int STILL_TICKS = 5;
    private static final double STILL_DISTANCE = 0.25;
    // How long the NPC stays away (10 seconds), and waits to try again when it could not leave (3 seconds).
    private static final int AVOID_TICKS = 200;
    private static final int RETRY_TICKS = 60;
    // Beside its point of interest the NPC stays, and this is how often it checks that it is still there.
    private static final int INTEREST_TICKS = 20;
    // How far someone with a dialog or shop open still holds the NPC, a bit over the reach of a click.
    private static final double TALK_DISTANCE = 5.0;
    // The NPC stops outside the space, not at its border: how much farther it goes, and looks for a spot.
    private static final double ASIDE_MARGIN = 1.0;
    private static final int ASIDE_SEARCH = 4;
    private static final int ASIDE_HEIGHT = 2;
    private static final int ASIDE_TRIES = 6;
    // Pathfinding needs the feet on the ground, and who gets off a horse may take a moment to land.
    private static final int LAND_TICKS = 20;

    private final Map<Player, Stay> stays = new WeakHashMap<>();
    private int nextTryTick;
    private int nextInterestTick;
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

    GiveWayGoal(PathfinderMob mob) {
        super(mob);
        this.setFlags(EnumSet.of(Flag.MOVE));
    }

    /** Called every tick, whether this goal is running or not. Only asks for the interest when it would leave. */
    void watch(BooleanSupplier atInterest) {
        SubLevel ship = this.ship();
        if (this.avoided != null && ship != this.avoidedShip) {
            this.avoided = null;
        }
        Deck deck = new Deck(ship, this.mob);
        Horse mount = RideGoal.mountOf(this.mob);
        double reach = mount == null ? SPACE : MOUNTED_SPACE;
        Vec3 feet = deck.toLocal(mount == null ? this.mob.position() : mount.position());
        boolean contested = this.isPlayerStillNear(deck, feet, reach);
        if (this.isDealing(deck, feet)) {
            this.leaving = false;
            if (this.walkingAside) {
                this.avoided = null;
                this.mob.getNavigation().stop();
            }
        } else if (!contested) {
            this.leaving = false;
        } else if (this.leaving || this.walkingAside || this.mob.tickCount < this.nextTryTick) {
            // Already leaving, or waiting to try again.
        } else if (mount == null && !this.isPlayerNear(deck, feet, SAME_PLACE) && this.staysAt(atInterest)) {
            // Busy, and the player is only beside it.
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

    /** Whether its trade or the helm holds the NPC here, looked up again only every INTEREST_TICKS. */
    private boolean staysAt(BooleanSupplier atInterest) {
        if (this.mob.tickCount < this.nextInterestTick) {
            return true;
        }
        if (!atInterest.getAsBoolean()) {
            return false;
        }
        this.nextInterestTick = this.mob.tickCount + INTEREST_TICKS;
        return true;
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

    private static boolean isWithin(Vec3 pos, Vec3 center, double distance) {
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
    }

    private void stepAside() {
        Deck deck = new Deck(this.avoidedShip, this.mob);
        BlockPos cell = deck.cellOf(this.mob);
        List<BlockPos> spots = deck.spotsAround(cell, (int) this.avoidedSpace + ASIDE_SEARCH, ASIDE_HEIGHT, 1);
        spots.removeIf(spot -> isWithin(Vec3.atBottomCenterOf(spot), this.avoided, this.avoidedSpace + ASIDE_MARGIN)
                || this.isPlayerNear(deck, Vec3.atBottomCenterOf(spot)) || this.isTaken(deck, spot));
        spots.sort(Comparator.comparingDouble(cell::distSqr));
        // Spread over the list, because the nearest ones may all be behind the same wall.
        int step = Math.max(1, spots.size() / ASIDE_TRIES);
        for (int i = 0; i < spots.size(); i += step) {
            if (this.walkTo(spots.get(i))) {
                return;
            }
        }
        LOGGER.info("[npcsAboard] {}: nowhere to step aside to", this.mob.getName().getString());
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
        Vec3 feet = new Deck(this.ship(), this.mob).toLocal(this.mob.position());
        if (this.avoided != null && isWithin(feet, this.avoided, this.avoidedSpace)) {
            this.nextTryTick = this.mob.tickCount + RETRY_TICKS;
        }
    }

    /** Where a player is, in deck coordinates, and since when. */
    private record Stay(Vec3 pos, int since) {
    }
}
