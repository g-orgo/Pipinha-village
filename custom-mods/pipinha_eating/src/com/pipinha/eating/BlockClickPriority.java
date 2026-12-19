package com.pipinha.eating;

import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

// Machines and stations that take food by right click (Seed Maker, Preserves Jar, cutting board...)
// have no menu, so the block entity is what tells them apart from plain blocks. Blocks without a
// block entity are listed in the tag. A block that ignores the food falls back to the normal eating.
public final class BlockClickPriority {
    private static final TagKey<Block> TAKES_FOOD_CLICK = TagKey.create(Registries.BLOCK,
            ResourceLocation.fromNamespaceAndPath("pipinha", "takes_food_click"));

    private BlockClickPriority() {
    }

    public static boolean takesClick(Minecraft minecraft) {
        if (minecraft.level == null || !(minecraft.hitResult instanceof BlockHitResult hit)
                || hit.getType() != HitResult.Type.BLOCK) {
            return false;
        }
        BlockState state = minecraft.level.getBlockState(hit.getBlockPos());
        return state.hasBlockEntity() || state.is(TAKES_FOOD_CLICK);
    }
}
