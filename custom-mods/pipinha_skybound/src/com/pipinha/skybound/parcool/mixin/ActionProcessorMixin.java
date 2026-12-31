package com.pipinha.skybound.parcool.mixin;

import com.alrex.parcool.api.action.Action;
import com.alrex.parcool.common.Parkourability;
import com.alrex.parcool.common.action.ActionProcessor;
import com.alrex.parcool.common.action.impl.HideInBlock;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.pipinha.skybound.hull.CreateDecks;
import com.pipinha.skybound.hull.CreateHull;
import com.pipinha.skybound.hull.Hull;
import com.pipinha.skybound.parcool.ContraptionFrame;
import com.pipinha.skybound.parcool.ContraptionParkour;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.HitResult;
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
        Hull contraption = ContraptionParkour.select(parkourability, action);
        Minecraft minecraft = Minecraft.getInstance();
        HitResult crosshair = minecraft.hitResult;
        // HideInBlock reads the block under the crosshair, which never is one of a Create contraption.
        CreateDecks.Pick looked = action instanceof HideInBlock && player.isLocalPlayer() && contraption instanceof CreateHull
                ? ContraptionParkour.lookedAt(player) : null;
        try (ContraptionFrame frame = ContraptionFrame.open(player, contraption)) {
            if (looked != null) {
                minecraft.hitResult = looked.hit();
            }
            original.call(parkourability, side, action, synchronizedData);
        } finally {
            if (looked != null) {
                minecraft.hitResult = crosshair;
            }
        }
        ContraptionParkour.afterProcess(player, action, contraption);
    }
}
