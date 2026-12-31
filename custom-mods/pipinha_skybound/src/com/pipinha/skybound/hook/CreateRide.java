package com.pipinha.skybound.hook;

import com.mojang.logging.LogUtils;
import com.oe.rehooked.entities.hook.HookEntity;
import com.pipinha.skybound.hull.CreateDecks;
import com.simibubi.create.content.contraptions.AbstractContraptionEntity;
import dev.ryanhcode.sable.sublevel.SubLevel;
import java.util.Collection;
import javax.annotation.Nullable;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

/**
 * Where a hooked player is on a Create contraption, to be taken along on the next tick. Create only carries
 * who stands on it, and Sable only tracks its own contraptions.
 *
 * @param local  the player in the contraption
 * @param parent the same point where the contraption is, before it moved
 * @param moved  what the contraption moved the player in this tick, in the world
 */
public record CreateRide(AbstractContraptionEntity contraption, Vec3 local, Vec3 parent, Vec3 moved) {
    private static final Logger LOGGER = LogUtils.getLogger();
    /** A longer step is the contraption being put somewhere else, not moving. */
    private static final double MAX_STEP = 8.0;

    /** Runs once a tick on each side, before ReHooked works out the pull. */
    @Nullable
    public static CreateRide next(Player player, Collection<HookEntity> hooks, @Nullable CreateRide previous) {
        AbstractContraptionEntity contraption = player.isPassenger() ? null : CreateHooks.common(hooks);
        String side = player.level().isClientSide() ? "client" : "server";
        if (contraption == null) {
            if (previous != null) {
                LOGGER.info("[createHook] {} no longer carried by contraption {}", side, previous.contraption.getId());
            }
            return null;
        }
        SubLevel ship = CreateHooks.shipOf(contraption);
        Vec3 moved = Vec3.ZERO;
        if (previous != null && previous.contraption == contraption) {
            moved = contraption.toGlobalVector(previous.local, 1.0F).subtract(previous.parent);
            if (ship != null) {
                moved = ship.logicalPose().transformNormal(moved);
            }
            if (moved.lengthSqr() > MAX_STEP * MAX_STEP) {
                LOGGER.info("[createHook] {} contraption {} jumped {}, not followed", side, contraption.getId(), moved);
                moved = Vec3.ZERO;
            }
            if (player.isLocalPlayer()) {
                CreateDecks.carry(player, contraption, moved);
            }
        } else {
            LOGGER.info("[createHook] {} carried by contraption {} ({})", side, contraption.getId(),
                    contraption.getContraption().getClass().getSimpleName());
        }
        Vec3 parent = ship == null ? player.position()
                : ship.logicalPose().transformPositionInverse(player.position());
        return new CreateRide(contraption, contraption.toLocalVector(parent, 1.0F), parent, moved);
    }
}
