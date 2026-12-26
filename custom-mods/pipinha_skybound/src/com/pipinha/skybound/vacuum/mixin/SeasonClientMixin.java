package com.pipinha.skybound.vacuum.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.pipinha.skybound.vacuum.VacuumBiome;
import glitchcore.event.client.ItemTooltipEvent;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import sereneseasons.api.SSItems;

/** Calendar and birch leaves. The priority puts it before pipinha_society, which writes the date on the calendar. */
@Pseudo
@Mixin(targets = "sereneseasons.init.ModClient", remap = false, priority = 500)
public abstract class SeasonClientMixin {
    @Inject(method = "onItemTooltip", at = @At("HEAD"), cancellable = true)
    private static void skybound$noDate(ItemTooltipEvent event, CallbackInfo ci) {
        Player player = event.getPlayer();
        if (player != null && event.getStack().getItem() == SSItems.CALENDAR
                && VacuumBiome.isVacuum(player.level(), player.blockPosition())) {
            event.getTooltip().add(Component.translatable("pipinha.season.vacuum").withStyle(ChatFormatting.GRAY));
            ci.cancel();
        }
    }

    /** The first tag check is the one of the biomes without seasonal colors. */
    @WrapOperation(method = "lambda$registerBlockColors$0", at = @At(value = "INVOKE", ordinal = 0,
            target = "Lnet/minecraft/core/Holder;is(Lnet/minecraft/tags/TagKey;)Z"))
    private static boolean skybound$plainBirch(Holder<?> biome, TagKey<?> tag, Operation<Boolean> original) {
        return VacuumBiome.isVacuum(biome) || original.call(biome, tag);
    }
}
