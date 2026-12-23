package com.pipinha.skybound.parcool.mixin;

import com.alrex.parcool.api.action.Action;
import com.alrex.parcool.common.Parkourability;
import com.alrex.parcool.common.action.ActionProcessor;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.pipinha.skybound.parcool.ContraptionFrame;
import com.pipinha.skybound.parcool.ContraptionParkour;
import dev.ryanhcode.sable.sublevel.SubLevel;
import java.util.Map;
import net.minecraft.world.entity.player.Player;
import net.neoforged.fml.LogicalSide;
import org.spongepowered.asm.mixin.Mixin;

/** Runs the actions that look at blocks in the coordinates of the contraption next to the player. */
@Mixin(ActionProcessor.class)
public abstract class ActionProcessorMixin {
    @WrapMethod(method = "processAction")
    private void pipinha$processOnContraption(
            Parkourability parkourability, LogicalSide side, Action action, Map<?, ?> synchronizedData, Operation<Void> original) {
        if (!side.isClient() || !ContraptionParkour.usesBlocks(action)) {
            original.call(parkourability, side, action, synchronizedData);
            return;
        }
        Player player = parkourability.player();
        SubLevel contraption = ContraptionParkour.select(parkourability, action);
        try (ContraptionFrame frame = ContraptionFrame.open(player, contraption)) {
            original.call(parkourability, side, action, synchronizedData);
        }
        ContraptionParkour.afterProcess(player, action, contraption);
    }
}
