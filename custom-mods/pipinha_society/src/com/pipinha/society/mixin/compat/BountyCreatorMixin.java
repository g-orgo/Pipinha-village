package com.pipinha.society.mixin.compat;

import com.pipinha.society.bounty.BoardObjectives;
import io.ejekta.bountiful.content.BountifulContent;
import io.ejekta.bountiful.content.BountyCreator;
import io.ejekta.bountiful.data.PoolEntry;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Papers only ask for what the player who opened the board already lives, instead of the whole decree pool. */
@Mixin(value = BountyCreator.class, remap = false)
public abstract class BountyCreatorMixin {

    @Shadow
    @Final
    private ServerLevel world;

    @Shadow
    @Final
    private BlockPos pos;

    @Shadow
    @Final
    private boolean rewardsFirst;

    /** Rewards are picked first (reverseMatchingAlgorithm off), so the fillers are the objectives. */
    @Inject(method = "getAllPossibleFillers", at = @At("RETURN"), cancellable = true)
    private void society$askOnlyForLivedContent(List<PoolEntry> rewards, CallbackInfoReturnable<List<PoolEntry>> cir) {
        if (!rewardsFirst || !(world.getBlockEntity(pos) instanceof BoardObjectives board)) {
            return;
        }
        Map<String, PoolEntry> entries = BountifulContent.INSTANCE.getPoolEntryMap();
        Set<String> posted = board.society$postedGifts();
        List<PoolEntry> lived = new ArrayList<>();
        for (String id : board.society$objectives()) {
            PoolEntry entry = entries.get(id);
            if (entry != null && !posted.contains(entry.getContent()) && entry.isValid(world.getServer())) {
                lived.add(entry);
            }
        }
        if (!lived.isEmpty()) {
            cir.setReturnValue(lived);
        }
    }
}
