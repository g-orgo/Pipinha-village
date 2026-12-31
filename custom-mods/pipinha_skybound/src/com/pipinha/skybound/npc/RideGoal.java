package com.pipinha.skybound.npc;

import com.mojang.logging.LogUtils;
import com.pipinha.skybound.hull.Hull;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.animal.horse.Horse;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

/**
 * Now and then Maria, the shepherd, sits on a tamed horse for a while. She never guides it: the game turns off the
 * movement of a horse with a mob on its back, and holdStill() drops the paths meant for her that would move it.
 */
final class RideGoal extends AboardGoal {
    static final String SHEPHERD = "shepherd";
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int SEARCH_INTERVAL_TICKS = 200;
    private static final int RADIUS = 16;
    private static final int HEIGHT = 6;
    // How many horses, nearest first, she tries to find a way to.
    private static final int CHOICES = 4;
    private static final int MIN_RIDE_TICKS = 600;
    private static final int MAX_RIDE_TICKS = 1200;
    private static final int MIN_BREAK_TICKS = 2400;
    private static final int MAX_BREAK_TICKS = 6000;
    private static final int MAX_WALK_TICKS = 600;
    private static final int REWALK_TICKS = 40;
    private static final double NEAR = 1.2;
    // From the center of the horse to the cell she gets on from.
    private static final double REACH = 2.0;

    private final GiveWayGoal space;
    @Nullable
    private Horse horse;
    // Where she gets on, and back to when she gets off: it is on the same side of a fence she walked in from.
    @Nullable
    private BlockPos spot;
    private int nextSearchTick;
    private int nextWalkTick;
    private int endTick;
    private boolean riding;
    private boolean lost;

    RideGoal(PathfinderMob mob, GiveWayGoal space) {
        super(mob);
        this.space = space;
        this.nextSearchTick = mob.tickCount + mob.getRandom().nextInt(MIN_BREAK_TICKS);
        this.setFlags(EnumSet.of(Flag.MOVE));
    }

    /** The tamed horse under Maria. Null for anyone else and for any other vehicle. */
    @Nullable
    static Horse mountOf(PathfinderMob mob) {
        return mob.getVehicle() instanceof Horse horse && horse.isTamed()
                && SHEPHERD.equals(NpcsAboard.villagerId(mob)) ? horse : null;
    }

    /** Called every tick: while she rides, her navigation is the one of the horse, for every goal and for EasyNPC. */
    static void holdStill(PathfinderMob mob) {
        Horse mount = mountOf(mob);
        if (mount != null) {
            mount.getNavigation().stop();
        }
    }

    @Override
    public boolean canUse() {
        Horse mount = mountOf(this.mob);
        if (mount != null) {
            // Saved on horseback: the ride goes on, so it also ends.
            this.horse = mount;
            this.spot = null;
            return true;
        }
        if (this.mob.tickCount < this.nextSearchTick || this.mob.isPassenger() || this.mob.isVehicle()) {
            return false;
        }
        this.nextSearchTick = this.mob.tickCount + SEARCH_INTERVAL_TICKS;
        Deck deck = new Deck(this.ship(), this.mob);
        List<Horse> horses = this.mob.level().getEntitiesOfClass(Horse.class,
                this.mob.getBoundingBox().inflate(RADIUS, HEIGHT, RADIUS), found -> this.canGetOn(deck, found));
        horses.sort(Comparator.comparingDouble(this.mob::distanceToSqr));
        for (Horse candidate : horses.subList(0, Math.min(CHOICES, horses.size()))) {
            if (this.walkBeside(deck, candidate)) {
                this.horse = candidate;
                return true;
            }
        }
        return false;
    }

    /** Not where a doorway, or a player while aboard, would make her get off right away. */
    private boolean canGetOn(Deck deck, Horse candidate) {
        return this.canCarry(candidate) && !candidate.isBaby() && !candidate.isVehicle() && !candidate.isPassenger()
                && !this.space.avoids(deck.cellOf(candidate)) && !deck.isDoorway(deck.cellOf(candidate))
                && (this.ship() == null
                || !this.space.isPlayerNear(deck, deck.toLocal(candidate.position()), GiveWayGoal.MOUNTED_SPACE));
    }

    /** A horse with her on its back neither swims nor runs away, so she leaves it free to do both. */
    private boolean canCarry(Horse candidate) {
        return candidate.isAlive() && candidate.isTamed() && !candidate.isInWater() && candidate.hurtTime == 0
                && !(candidate.getLeashHolder() instanceof Player);
    }

    private boolean walkBeside(Deck deck, Horse candidate) {
        BlockPos cell = deck.cellOf(candidate);
        for (int dy : new int[] {0, -1, 1}) {
            for (Direction side : Direction.Plane.HORIZONTAL) {
                BlockPos beside = cell.relative(side).above(dy);
                if (this.isFree(deck, beside, candidate)
                        && (beside.equals(deck.cellOf(this.mob)) || this.walkTo(beside))) {
                    this.spot = beside;
                    return true;
                }
            }
        }
        return false;
    }

    private boolean isFree(Deck deck, BlockPos cell, Horse beside) {
        AABB body = AABB.ofSize(deck.toWorld(Vec3.atCenterOf(cell)), 0.8, 1.0, 0.8);
        return deck.canStand(cell) && this.mob.level().getEntitiesOfClass(LivingEntity.class, body,
                entity -> entity != this.mob && entity != beside && !entity.isSpectator()).isEmpty();
    }

    @Override
    public void start() {
        this.lost = false;
        this.riding = false;
        this.endTick = this.mob.tickCount + MAX_WALK_TICKS;
        // The goal this one interrupts clears the path found in canUse, so tick() walks right away.
        this.nextWalkTick = this.mob.tickCount;
        if (this.mob.getVehicle() == this.horse) {
            this.beginRide();
        }
    }

    private void beginRide() {
        this.riding = true;
        this.endTick = this.mob.tickCount + Mth.nextInt(this.mob.getRandom(), MIN_RIDE_TICKS, MAX_RIDE_TICKS);
        LOGGER.info("[npcsAboard] {}: on a horse at {}", SHEPHERD, this.horse.blockPosition().toShortString());
    }

    @Override
    public boolean canContinueToUse() {
        if (this.lost || this.horse == null || this.mob.tickCount >= this.endTick || !this.canCarry(this.horse)) {
            return false;
        }
        return this.riding ? this.mob.getVehicle() == this.horse : !this.mob.isPassenger() && !this.mob.isVehicle();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        if (this.riding || this.horse == null || this.spot == null) {
            return;
        }
        this.passReachedNode();
        Deck deck = new Deck(this.ship(), this.mob);
        if (this.mob.tickCount % 20 == 0 && !this.canGetOn(deck, this.horse)) {
            this.lost = true;
            return;
        }
        Vec3 station = Vec3.atBottomCenterOf(this.spot);
        boolean arrived = deck.toLocal(this.mob.position()).distanceTo(station) <= NEAR;
        if (arrived && this.isBesideHorse(deck, station)) {
            // Her own path, before her navigation becomes the one of the horse.
            this.walk().stop();
            if (this.canGetOn(deck, this.horse) && this.mob.startRiding(this.horse)) {
                RideGoal.holdStill(this.mob);
                this.beginRide();
            } else {
                this.lost = true;
            }
        } else if (this.walk().isDone() && this.mob.tickCount >= this.nextWalkTick) {
            // Not there yet, or the horse walked on.
            this.nextWalkTick = this.mob.tickCount + REWALK_TICKS;
            this.lost = !this.walkBeside(deck, this.horse);
        }
    }

    private boolean isBesideHorse(Deck deck, Vec3 station) {
        return deck.toLocal(this.horse.position()).distanceTo(station) <= REACH;
    }

    /** Also when another goal takes over, as when a player aboard wants space: she always gets off first. */
    @Override
    public void stop() {
        super.stop();
        if (this.horse != null && this.mob.getVehicle() == this.horse) {
            Hull ship = this.ship();
            this.mob.stopRiding();
            Deck deck = new Deck(ship, this.mob);
            if (!this.mob.isPassenger() && this.spot != null
                    && this.isBesideHorse(deck, Vec3.atBottomCenterOf(this.spot))
                    && this.isFree(deck, this.spot, this.horse)) {
                Vec3 ground = deck.toWorld(Vec3.atBottomCenterOf(this.spot));
                this.mob.teleportTo(ground.x, ground.y, ground.z);
            }
            LOGGER.info("[npcsAboard] {}: off the horse", SHEPHERD);
        }
        this.horse = null;
        this.spot = null;
        this.riding = false;
        this.nextSearchTick = this.mob.tickCount
                + Mth.nextInt(this.mob.getRandom(), MIN_BREAK_TICKS, MAX_BREAK_TICKS);
    }
}
