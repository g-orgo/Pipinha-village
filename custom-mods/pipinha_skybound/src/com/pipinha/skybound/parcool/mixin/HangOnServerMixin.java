package com.pipinha.skybound.parcool.mixin;

import com.alrex.parcool.api.action.Action;
import com.alrex.parcool.api.action.ActionEntry;
import com.alrex.parcool.api.action.ContinuableAction;
import com.alrex.parcool.common.Parkourability;
import com.alrex.parcool.common.action.impl.HangOn;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;

/** Hanging breaks the fall, as in ParCool 3.4: climbing up afterwards must not hurt. */
@Mixin(HangOn.class)
public abstract class HangOnServerMixin extends ContinuableAction {
    private HangOnServerMixin(Parkourability parkourability, ActionEntry<? extends Action> entry) {
        super(parkourability, entry);
    }

    @Override
    public void onWorkingTickInServer() {
        super.onWorkingTickInServer();
        Player player = this.parkourability.player();
        // Negative after a rescue from the void (voidFall.js), which must last until the landing.
        if (player.fallDistance > 0.0F) {
            player.fallDistance = 0.0F;
        }
    }
}
