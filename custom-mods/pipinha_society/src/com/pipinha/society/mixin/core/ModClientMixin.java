package com.pipinha.society.mixin.core;

import com.pipinha.society.season.SeasonState;
import com.pipinha.society.season.SeasonText;
import glitchcore.event.client.ItemTooltipEvent;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import sereneseasons.api.SSItems;
import sereneseasons.init.ModClient;
import sereneseasons.init.ModConfig;

/** Calendar item: the date in weeks instead of "early", "mid" and "late". */
@Mixin(value = ModClient.class, remap = false)
public abstract class ModClientMixin {

    @Inject(method = "onItemTooltip", at = @At("HEAD"), cancellable = true)
    private static void society$weeks(ItemTooltipEvent event, CallbackInfo ci) {
        Player player = event.getPlayer();
        if (event.getStack().getItem() != SSItems.CALENDAR || player == null
                || !ModConfig.seasons.isDimensionWhitelisted(player.level().dimension())) {
            return;
        }
        event.getTooltip().add(SeasonText.date(player.level(), false).withStyle(ChatFormatting.GRAY));
        if (!SeasonState.tropicalRegion) {
            event.getTooltip().add(Component.translatable("pipinha.season.tropical_biomes",
                    SeasonText.date(player.level(), true)).withStyle(ChatFormatting.DARK_GRAY));
        }
        ci.cancel();
    }
}
