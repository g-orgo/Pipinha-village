package com.pipinha.skybound.npc;

import com.mojang.logging.LogUtils;
import dev.ryanhcode.sable.sublevel.SubLevel;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

/**
 * Respects the space of the players, on land and on a contraption. When a player and the NPC share the same two blocks
 * for a while, the NPC walks away and no goal brings it back until the place has been free for some seconds.
 */
final class GiveWayGoal extends AboardGoal {
    private static final Logger LOGGER = LogUtils.getLogger();
    static final int WATCH_INTERVAL_TICKS = 10;
    private static final double SPACE = 2.0;
    private static final double SPACE_HEIGHT = 2.0;
    // How long both must share the space before the NPC leaves (3 seconds), and stays away (10 seconds).
    private static final int CONTEST_TICKS = 60;
    private static final int AVOID_TICKS = 200;
    // The NPC stops outside the space, not at its border.
    private static final double ASIDE_DISTANCE = 3.0;
    private static final int ASIDE_RADIUS = 6;
    private static final int ASIDE_HEIGHT = 2;
    private static final int ASIDE_TRIES = 6;

    private int contestedTicks;
    private boolean leaving;
    private boolean walkingAside;
    // Center of the space left to a player, in plot coordinates while on a contraption.
    @Nullable
    private Vec3 avoided;
    @Nullable
    private SubLevel avoidedShip;
    private int avoidedUntil;

    GiveWayGoal(PathfinderMob mob) {
        super(mob);
        this.setFlags(EnumSet.of(Flag.MOVE));
    }

    /** Called every WATCH_INTERVAL_TICKS, whether this goal is running or not. */
    void watch() {
        SubLevel ship = this.ship();
        if (this.avoided != null && ship != this.avoidedShip) {
            this.avoided = null;
        }
        Deck deck = new Deck(ship, this.mob);
        Vec3 feet = deck.toLocal(this.mob.position());
        this.contestedTicks = this.isPlayerNear(deck, feet, true) ? this.contestedTicks + WATCH_INTERVAL_TICKS : 0;
        if (this.contestedTicks >= CONTEST_TICKS) {
            this.contestedTicks = 0;
            this.leaving = true;
            this.avoid(ship, feet);
            LOGGER.info("[npcsAboard] {}: giving way to a player at {}", this.mob.getName().getString(),
                    BlockPos.containing(feet).toShortString());
        }
        if (this.avoided == null) {
            return;
        }
        if (this.isPlayerNear(deck, this.avoided, false)) {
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

    /** Leaves a place to the players until it has been free of them for AVOID_TICKS. */
    void avoid(@Nullable SubLevel ship, Vec3 center) {
        this.avoided = center;
        this.avoidedShip = ship;
        this.avoidedUntil = this.mob.tickCount + AVOID_TICKS;
    }

    boolean avoids(BlockPos pos) {
        return this.avoided != null && isWithin(Vec3.atBottomCenterOf(pos), this.avoided, SPACE);
    }

    /**
     * Distances are taken on the deck, so a tilted contraption or a player on another floor does not confuse them. Who
     * has a screen open (dialog, shop) is dealing with the NPC, not competing for its place.
     */
    boolean isPlayerNear(Deck deck, Vec3 center, boolean ignoreBusy) {
        for (Player player : this.mob.level().players()) {
            if (!player.isSpectator() && !(ignoreBusy && player.containerMenu != player.inventoryMenu)
                    && isWithin(deck.toLocal(player.position()), center, SPACE)) {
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
        return this.avoided != null && !this.mob.isPassenger() && !this.mob.isVehicle();
    }

    /** Walks from here, not from canUse(): the goal this one interrupts clears the path on its way out. */
    @Override
    public void start() {
        this.walkingAside = true;
        Deck deck = new Deck(this.avoidedShip, this.mob);
        BlockPos cell = deck.cellOf(this.mob);
        List<BlockPos> spots = deck.spotsAround(cell, ASIDE_RADIUS, ASIDE_HEIGHT, 1);
        spots.removeIf(spot -> isWithin(Vec3.atBottomCenterOf(spot), this.avoided, ASIDE_DISTANCE)
                || this.isPlayerNear(deck, Vec3.atBottomCenterOf(spot), false) || this.isTaken(deck, spot));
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
        return !this.mob.getNavigation().isDone() && this.ship() == this.avoidedShip;
    }

    @Override
    public void stop() {
        super.stop();
        this.walkingAside = false;
    }
}
