package com.pipinha.skybound.npc;

import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * EasyNPC gives its people no attachment point for vehicles, so the game puts their feet, and not their seat, on the
 * back of the horse. They have the body of a player, so they sit as low as one.
 */
public final class RiderSeat {
    private RiderSeat() {
    }

    public static boolean isOnHorse(PathfinderMob mob) {
        return RideGoal.mountOf(mob) != null;
    }

    public static Vec3 point(PathfinderMob mob) {
        return Player.DEFAULT_VEHICLE_ATTACHMENT.scale(mob.getScale());
    }
}
