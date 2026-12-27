package com.pipinha.curiosfix.glide;

import tictim.paraglider.ParagliderUtils;
import tictim.paraglider.api.movement.MovementPlugin;
import tictim.paraglider.api.movement.ParagliderPlayerStates;
import tictim.paraglider.api.plugin.ParagliderPlugin;

/** Found by Paraglider through the annotation. Adds the Curios slot as a second way to start gliding. */
@ParagliderPlugin
public class GliderSlotPlugin implements MovementPlugin {

    /** Same priority as the held paraglider: under flying, elytra, vehicles and water. */
    private static final double PRIORITY = 3.0;

    @Override
    public void registerStateConnections(PlayerStateConnectionRegister register) {
        register.connect(ParagliderPlayerStates.IDLE, ParagliderPlayerStates.PARAGLIDING,
                context -> !context.player().onGround() && ParagliderUtils.canUseParaglider(context)
                        && GliderSlot.wantsToGlide(context.player()),
                PRIORITY);
    }
}
