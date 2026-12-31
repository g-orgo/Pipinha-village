package com.pipinha.langfilter.mixin.search;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.pipinha.langfilter.search.EnglishNames;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// Searches that go through the tooltip lines: creative inventory and recipe book (vanilla),
// Tom's Storage terminals, FTB Filter System, Tanuki Decor workbench and CreativeCore selectors.
@Mixin(
    targets = {
        "net.minecraft.client.multiplayer.SessionSearchTrees",
        "com.tom.storagemod.screen.AbstractStorageTerminalScreen",
        "dev.ftb.mods.ftbfiltersystem.client.gui.ItemConfigScreen$SearchEntry",
        "tanukidecor.client.ClientRecipeCollections",
        "team.creative.creativecore.common.gui.control.collection.GuiStackSelector"
    },
    remap = false
)
public abstract class TooltipSearchMixin {
    @WrapOperation(
        method = "*",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/item/ItemStack;getTooltipLines(Lnet/minecraft/world/item/Item$TooltipContext;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/item/TooltipFlag;)Ljava/util/List;"
        )
    )
    private static List<Component> pipinha_langfilter$addEnglish(
        ItemStack stack, Item.TooltipContext context, Player player, TooltipFlag flag, Operation<List<Component>> original
    ) {
        return EnglishNames.withName(original.call(stack, context, player, flag), stack);
    }
}
