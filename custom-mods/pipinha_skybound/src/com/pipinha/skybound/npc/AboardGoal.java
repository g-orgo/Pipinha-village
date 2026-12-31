package com.pipinha.skybound.npc;

import com.mojang.logging.LogUtils;
import com.pipinha.skybound.hull.CreateDecks;
import com.pipinha.skybound.hull.CreateHull;
import com.pipinha.skybound.hull.Hull;
import com.pipinha.skybound.hull.SableHull;
import com.simibubi.create.content.contraptions.AbstractContraptionEntity;
import com.simibubi.create.content.trains.entity.CarriageContraptionEntity;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.companion.math.BoundingBox3d;
import dev.ryanhcode.sable.mixinterface.entity.entity_sublevel_collision.EntityMovementExtension;
import dev.ryanhcode.sable.sublevel.SubLevel;
import java.util.HashSet;
import java.util.List;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.horse.Horse;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

/** Base of the goals that only exist while the NPC stands on a contraption, of Sable or of Create. */
abstract class AboardGoal extends Goal {
    private static final Logger LOGGER = LogUtils.getLogger();
    // Sable stops tracking the contraption while the NPC is in the air (a step up, a wave).
    private static final int AIRBORNE_GRACE_TICKS = 20;
    // How long a Create contraption stands still before who is on it counts as being on land.
    private static final int RESTING_TICKS = 100;
    private static final double STILL = 1.0E-8;
    // How often to look for a deck under an NPC that Sable tracks on none.
    private static final int DECK_LOOK_TICKS = 10;
    // Same speed the villager presets use to stroll.
    protected static final double SPEED = 0.6;
    // How close to a node of the path counts as reached, the same as the game uses for a body this wide.
    private static final double NODE_REACHED = 0.45;

    protected final PathfinderMob mob;
    @Nullable
    private Hull ship;
    private int lastAboardTick;
    private int nextDeckLookTick;
    private int lastMovedTick = -RESTING_TICKS - 1;

    protected AboardGoal(PathfinderMob mob) {
        this.mob = mob;
    }

    protected DeckWalk walk() {
        return DeckWalk.of(this.mob);
    }

    /** The contraption under the NPC (under the horse, while Maria rides), or null on land. */
    @Nullable
    protected Hull ship() {
        Horse mount = RideGoal.mountOf(this.mob);
        Entity body = mount == null ? this.mob : mount;
        SubLevel tracked = Sable.HELPER.getTrackingSubLevel(body);
        if (tracked == null && this.mob.tickCount >= this.nextDeckLookTick) {
            this.nextDeckLookTick = this.mob.tickCount + DECK_LOOK_TICKS;
            tracked = this.deckUnder(body);
        }
        Hull under = tracked != null ? Hull.of(tracked) : this.travellingUnder(body);
        if (under != null) {
            this.ship = under;
            this.lastAboardTick = this.mob.tickCount;
        } else if (this.mob.tickCount - this.lastAboardTick > AIRBORNE_GRACE_TICKS) {
            this.ship = null;
        }
        if (this.ship != null && this.ship.isRemoved()) {
            this.ship = null;
        }
        return this.mob.isVehicle() || this.mob.isPassenger() && mount == null ? null : this.ship;
    }

    /**
     * The Create contraption under the NPC, while it goes somewhere. An elevator waiting at a floor or a lowered bridge
     * is part of the place: kept aboard, the NPC would never step off it. On a train it is always aboard.
     */
    @Nullable
    private Hull travellingUnder(Entity body) {
        AbstractContraptionEntity contraption = CreateDecks.under(body);
        if (contraption == null) {
            return null;
        }
        CreateHull hull = new CreateHull(contraption);
        if (contraption instanceof CarriageContraptionEntity || hull.motionAt(body.position()).lengthSqr() > STILL) {
            this.lastMovedTick = this.mob.tickCount;
        }
        return this.mob.tickCount - this.lastMovedTick <= RESTING_TICKS ? hull : null;
    }

    /**
     * Sable only tracks who touches a block of the contraption. An NPC held up by anything else (a moving part of Create)
     * counted as being on land, and looked for its way on the ground far below the deck.
     */
    @Nullable
    private SubLevel deckUnder(Entity body) {
        if (new Deck(null, this.mob).hasFloorUnder(body.position())) {
            return null;
        }
        BoundingBox3d around = new BoundingBox3d(body.getBoundingBox().expandTowards(0.0, -Deck.FLOOR_DEPTH, 0.0));
        for (SubLevel near : Sable.HELPER.getAllIntersecting(this.mob.level(), around)) {
            if (!near.isRemoved() && new Deck(Hull.of(near), this.mob).hasFloorUnder(body.position())) {
                if (!Hull.of(near).equals(this.ship)) {
                    LOGGER.info("[npcsAboard] {}: on a deck Sable does not track, at {}", this.mob.getName().getString(),
                            BlockPos.containing(body.position()).toShortString());
                }
                return near;
            }
        }
        return null;
    }

    /** Sable's pathfinding takes plot coordinates while the NPC is aboard. False when there is no way there. */
    protected boolean walkTo(BlockPos spot) {
        if (this.ship() instanceof CreateHull create) {
            return this.walk().start(create, new Deck(create, this.mob), List.of(spot));
        }
        return this.follow(this.findPath(() -> this.mob.getNavigation().createPath(spot, 0)));
    }

    /** Walks to whichever of the spots is reached first. One search for all of them, so none within reach is missed. */
    protected boolean walkToNearest(List<BlockPos> spots) {
        if (this.ship() instanceof CreateHull create) {
            return !spots.isEmpty() && this.walk().start(create, new Deck(create, this.mob), new HashSet<>(spots));
        }
        return !spots.isEmpty()
                && this.follow(this.findPath(() -> this.mob.getNavigation().createPath(new HashSet<>(spots), 0)));
    }

    private boolean follow(@Nullable Path path) {
        if (path == null || !path.canReach()) {
            return false;
        }
        // Ends a walk that began on a Create contraption.
        this.walk().stop();
        return this.mob.getNavigation().moveTo(path, SPEED);
    }

    /** Sable starts the path from the contraption it tracks, so on a deck it does not track it is told of it meanwhile. */
    @Nullable
    private Path findPath(Supplier<Path> search) {
        if (!(this.ship() instanceof SableHull deck) || this.mob.isPassenger() || Sable.HELPER.getTrackingSubLevel(this.mob) != null) {
            return search.get();
        }
        EntityMovementExtension movement = (EntityMovementExtension) this.mob;
        movement.sable$setTrackingSubLevel(deck.ship());
        try {
            return search.get();
        } finally {
            movement.sable$setTrackingSubLevel(null);
        }
    }

    /**
     * Aboard, Sable rounds each node to a block of the world, up to half a block away from where the NPC is sent. It could
     * stand right on a node, the first one included, without the game noticing, stopped until the path timed out after
     * five seconds. So the distance is taken here to the real place of the node.
     */
    protected void passReachedNode() {
        Path path = this.mob.getNavigation().getPath();
        if (this.ship() == null || path == null || path.isDone()) {
            return;
        }
        Vec3 offset = path.getNextEntityPos(this.mob).subtract(this.mob.position());
        if (offset.horizontalDistance() <= NODE_REACHED && Math.abs(offset.y) < 1.0) {
            path.advance();
        }
    }

    @Override
    public void stop() {
        this.walk().stop();
    }
}
