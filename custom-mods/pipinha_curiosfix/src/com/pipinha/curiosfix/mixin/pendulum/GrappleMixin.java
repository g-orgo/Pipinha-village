package com.pipinha.curiosfix.mixin.pendulum;

import com.alrex.parcool.client.input.ParCoolKeyBinds;
import com.alrex.parcool.common.action.impl.Grapple;
import com.alrex.parcool.common.item.misc.GrapplingHookItem;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.pipinha.curiosfix.client.PendulumKey;
import com.pipinha.curiosfix.pendulum.PendulumSlot;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Slice;

/** ParCool's hook also swings from its Curios slot, thrown and let go with its own key. In the hand it is unchanged. */
@Mixin(value = Grapple.class, remap = false)
public abstract class GrappleMixin {

    @WrapOperation(method = {"canStart", "canContinue"}, require = 2, at = @At(value = "INVOKE",
            target = "Lcom/alrex/parcool/common/item/misc/GrapplingHookItem;isHeld(Lnet/minecraft/world/entity/player/Player;)Z"))
    private boolean pipinha$heldOrWorn(Player player, Operation<Boolean> original) {
        return original.call(player) || PendulumSlot.isWorn(player);
    }

    /** The attack button only counts with the hook in the hand: a sword must not throw it or let it go. */
    @WrapOperation(method = {"canStart", "canContinue"}, require = 2, at = @At(value = "INVOKE",
            target = "Lcom/alrex/parcool/client/input/ParCoolKeyBinds$InputState;isJustPressed()Z"),
            slice = @Slice(from = @At(value = "FIELD",
                    target = "Lcom/alrex/parcool/client/input/ParCoolKeyBinds;ATTACK:Lcom/alrex/parcool/client/input/ParCoolKeyBinds$LogicalInput;")))
    private boolean pipinha$attackOrOwnKey(ParCoolKeyBinds.InputState attack, Operation<Boolean> original) {
        Player player = Minecraft.getInstance().player;
        return PendulumKey.isJustPressed()
                || player != null && GrapplingHookItem.isHeld(player) && original.call(attack);
    }
}
