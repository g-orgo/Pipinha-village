package com.pipinha.society.mixin.compat;

import com.pipinha.society.bounty.BoardObjectives;
import io.ejekta.bountiful.components.BountyDataEntry;
import io.ejekta.bountiful.components.BountyStack;
import io.ejekta.bountiful.content.board.BoardBlockEntity;
import io.ejekta.bountiful.content.board.BountyInventory;
import io.ejekta.bountiful.content.gui.BoardScreenHandler;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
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
public abstract class BountyBoardMixin implements BoardObjectives {

    /** Same key as kubejs updateBountyBoard.js. */
    @Unique
    private static final String SOCIETY$OBJECTIVES_KEY = "pipinhaObjectives";

    @Unique
    private List<String> society$objectives = List.of();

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

    @Override
    public List<String> society$objectives() {
        return society$objectives;
    }

    @Override
    public Set<String> society$postedGifts() {
        Set<String> gifts = new HashSet<>();
        for (int slot = 0; slot < bounties.getContainerSize(); slot++) {
            for (BountyDataEntry entry : new BountyStack(bounties.getItem(slot)).getObjs()) {
                if (entry.getContent().startsWith("society:gift/")) {
                    gifts.add(entry.getContent());
                }
            }
        }
        return gifts;
    }

    @Inject(method = "loadAdditional", at = @At("HEAD"))
    private void society$loadObjectives(CompoundTag tag, HolderLookup.Provider registries, CallbackInfo ci) {
        List<String> ids = new ArrayList<>();
        for (Tag id : tag.getList(SOCIETY$OBJECTIVES_KEY, Tag.TAG_STRING)) {
            ids.add(id.getAsString());
        }
        society$objectives = List.copyOf(ids);
    }

    @Inject(method = "saveAdditional", at = @At("TAIL"))
    private void society$saveObjectives(CompoundTag tag, HolderLookup.Provider registries, CallbackInfo ci) {
        if (society$objectives.isEmpty()) {
            return;
        }
        ListTag ids = new ListTag();
        for (String id : society$objectives) {
            ids.add(StringTag.valueOf(id));
        }
        tag.put(SOCIETY$OBJECTIVES_KEY, ids);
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
