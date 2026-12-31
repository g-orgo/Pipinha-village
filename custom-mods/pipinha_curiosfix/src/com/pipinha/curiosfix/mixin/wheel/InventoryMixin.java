package com.pipinha.curiosfix.mixin.wheel;

import com.pipinha.curiosfix.wheel.HandLinks;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Curios items in use from the hotbar cannot be dropped, nor pushed away by picking a block. A placed
 * sleeping bag that came from a Curios slot goes back to it when picked up.
 */
@Mixin(Inventory.class)
public abstract class InventoryMixin {

    @Shadow
    @Final
    public Player player;
    @Shadow
    public int selected;

    @Shadow
    public abstract int getSuitableHotbarSlot();

    @Inject(method = "removeFromSelected", at = @At("HEAD"), cancellable = true)
    private void pipinha$keepLinkedItem(boolean fullStack, CallbackInfoReturnable<ItemStack> cir) {
        if (HandLinks.isLocked(player, selected)) {
            cir.setReturnValue(ItemStack.EMPTY);
        }
    }

    @Inject(method = "getSuitableHotbarSlot", at = @At("RETURN"), cancellable = true)
    private void pipinha$skipLinkedSlots(CallbackInfoReturnable<Integer> cir) {
        if (!HandLinks.isLocked(player, cir.getReturnValueI())) {
            return;
        }
        for (int i = 1; i < 9; i++) {
            int slot = (selected + i) % 9;
            if (!HandLinks.isLocked(player, slot)) {
                cir.setReturnValue(slot);
                return;
            }
        }
    }

    /** Only when all nine hotbar slots are linked. */
    @Inject(method = {"pickSlot", "setPickedItem"}, at = @At("HEAD"), cancellable = true)
    private void pipinha$noRoomToPick(CallbackInfo ci) {
        if (HandLinks.isLocked(player, getSuitableHotbarSlot())) {
            ci.cancel();
        }
    }

    /** Whatever is left of the stack is added as usual. */
    @Inject(method = "add(Lnet/minecraft/world/item/ItemStack;)Z", at = @At("HEAD"), cancellable = true)
    private void pipinha$takeBackBag(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (!stack.isEmpty() && player instanceof ServerPlayer serverPlayer) {
            HandLinks.takeBackBag(serverPlayer, stack);
            if (stack.isEmpty()) {
                cir.setReturnValue(true);
            }
        }
    }
}
