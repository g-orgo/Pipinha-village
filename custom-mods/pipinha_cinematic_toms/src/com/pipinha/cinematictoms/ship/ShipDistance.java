package com.pipinha.cinematictoms.ship;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.companion.SubLevelAccess;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;

public final class ShipDistance {
    public static final boolean SABLE = ModList.get().isLoaded("sable");

    private ShipDistance() {
    }

    // Blocks of a Sable contraption live in a far away plot, so the point is brought to where it is
    // seen in the world before measuring.
    public static double toSqr(Player player, Vec3 point) {
        return SABLE ? Plot.toSqr(player, point) : player.distanceToSqr(point);
    }

    private static final class Plot {
        static double toSqr(Player player, Vec3 point) {
            Vec3i block = BlockPos.containing(point);
            SubLevelAccess ship = Sable.HELPER.getContaining(player.level(), block);
            return player.position().distanceToSqr(ship == null ? point : ship.logicalPose().transformPosition(point));
        }
    }
}
