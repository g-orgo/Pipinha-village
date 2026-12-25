package com.pipinha.skybound.npc;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.sublevel.SubLevel;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.horse.Horse;
import net.minecraft.world.level.pathfinder.Path;

/** Base of the goals that only exist while the NPC stands on a Sable contraption. */
abstract class AboardGoal extends Goal {
    // Sable stops tracking the contraption while the NPC is in the air (a step up, a wave).
    private static final int AIRBORNE_GRACE_TICKS = 20;
    // Same speed the villager presets use to stroll.
    protected static final double SPEED = 0.6;

    protected final PathfinderMob mob;
    @Nullable
    private SubLevel ship;
    private int lastAboardTick;

    protected AboardGoal(PathfinderMob mob) {
        this.mob = mob;
    }

    /** The contraption under the NPC (under the horse, while Maria rides), or null on land. */
    @Nullable
    protected SubLevel ship() {
        Horse mount = RideGoal.mountOf(this.mob);
        SubLevel tracked = Sable.HELPER.getTrackingSubLevel(mount == null ? this.mob : mount);
        if (tracked != null) {
            this.ship = tracked;
            this.lastAboardTick = this.mob.tickCount;
        } else if (this.mob.tickCount - this.lastAboardTick > AIRBORNE_GRACE_TICKS) {
            this.ship = null;
        }
        if (this.ship != null && this.ship.isRemoved()) {
            this.ship = null;
        }
        return this.mob.isVehicle() || this.mob.isPassenger() && mount == null ? null : this.ship;
    }

    /** Sable's pathfinding takes plot coordinates while the NPC is aboard. False when there is no way there. */
    protected boolean walkTo(BlockPos spot) {
        Path path = this.mob.getNavigation().createPath(spot, 0);
        return path != null && path.canReach() && this.mob.getNavigation().moveTo(path, SPEED);
    }

    @Override
    public void stop() {
        this.mob.getNavigation().stop();
    }
}
