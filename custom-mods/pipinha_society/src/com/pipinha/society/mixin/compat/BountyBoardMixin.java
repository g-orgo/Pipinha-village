package com.pipinha.society.mixin.compat;

import io.ejekta.bountiful.content.board.BoardBlockEntity;
import io.ejekta.bountiful.content.board.BountyInventory;
import io.ejekta.bountiful.content.gui.BoardScreenHandler;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The papers of a bounty board stay put while somebody reads them. Bountiful swaps papers every
 * updateFrequencySecs; here the swap waits for the screen to close, and Bountiful's own catch-up
 * (it compares lastUpdated) then makes up for the wait.
 */
@Mixin(value = BoardBlockEntity.class, remap = false)
public abstract class BountyBoardMixin {

    @Shadow
    @Final
    private BountyInventory bounties;

    @Shadow
    private void upkeepBountyGeneration() {
        throw new AssertionError();
    }

    @Unique
    private boolean society$isBeingRead() {
        BlockEntity self = (BlockEntity) (Object) this;
        Level level = self.getLevel();
        if (level == null) {
            return false;
        }
        for (Player player : level.players()) {
            if (player.containerMenu instanceof BoardScreenHandler menu
                    && menu.getContainer().getPos().equals(self.getBlockPos())) {
                return true;
            }
        }
        return false;
    }

    /** Loading only overwrites the slots present in the tag: without this, papers dropped by the daily reset stayed on the board. */
    @Inject(method = "loadAdditional", at = @At("HEAD"))
    private void society$dropOldPapers(CompoundTag tag, HolderLookup.Provider registries, CallbackInfo ci) {
        bounties.clearContent();
    }

    /** An empty board still fills up: there is nothing on it to swap. */
    @Inject(method = "upkeepBountyGeneration", at = @At("HEAD"), cancellable = true)
    private void society$waitForReader(CallbackInfo ci) {
        if (!bounties.isEmpty() && society$isBeingRead()) {
            ci.cancel();
        }
    }

    @Inject(method = "handleVillagerVisit", at = @At("HEAD"), cancellable = true)
    private void society$villagerWaitsForReader(Villager villager, CallbackInfo ci) {
        if (society$isBeingRead()) {
            ci.cancel();
        }
    }

    /** The daily reset (kubejs updateBountyBoard.js) empties the board on the click that opens it: fill it before the screen shows. */
    @Inject(method = "createMenu", at = @At("HEAD"))
    private void society$fillBeforeOpening(int id, Inventory inventory, Player player, CallbackInfoReturnable<AbstractContainerMenu> cir) {
        if (bounties.isEmpty()) {
            upkeepBountyGeneration();
        }
    }
}
