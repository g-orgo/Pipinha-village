package com.pipinha.deerfix.mixin;

import com.evandev.redomesticate.api.ICommandableMob;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;

/** Every click path of Redomesticate (its event, Mob, Wolf, Cat, Parrot) ends in this one method. */
@Mixin(ICommandableMob.class)
public interface CommandableMobMixin {

    /**
     * @author Pipinha's Village
     * @reason Only the pet wheel changes a pet's mode (kubejs petModeWheel.js, which sets the command directly).
     * A plain right click must not cycle wander/stay/follow nor print "(pet) is wandering".
     */
    @Overwrite
    default void playerSetCommand(Player player, Mob pet) {
    }
}
