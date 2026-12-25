package com.pipinha.society.mixin.compat;

import club.iananderson.seasonhud.client.gui.ShowDay;
import club.iananderson.seasonhud.impl.season.CurrentFertility;
import club.iananderson.seasonhud.impl.season.CurrentSeason;
import club.iananderson.seasonhud.impl.season.components.Seasons;
import club.iananderson.seasonhud.impl.season.components.SubSeasons;
import club.iananderson.seasonhud.impl.season.mods.SeasonModHelper;
import com.pipinha.society.season.SeasonText;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = CurrentSeason.class, remap = false)
public abstract class CurrentSeasonMixin {

    @Shadow
    @Final
    private Minecraft mc;
    @Shadow
    @Final
    private Player player;
    @Shadow
    @Final
    private SeasonModHelper seasonModHelper;

    @Inject(method = "getText(Lclub/iananderson/seasonhud/client/gui/ShowDay;Z)Lnet/minecraft/network/chat/Component;",
            at = @At("HEAD"), cancellable = true)
    private void society$weeks(ShowDay showDay, boolean subSeason, CallbackInfoReturnable<Component> cir) {
        if (showDay != ShowDay.NONE && !CurrentFertility.getInstance(mc).shouldOverwriteSeason()) {
            cir.setReturnValue(SeasonText.hud(player.level(), seasonModHelper.isTropicalSeason(player)));
        }
    }

    /** Preview of the SeasonHUD options screen. */
    @Inject(method = "getText(Lclub/iananderson/seasonhud/impl/season/components/Seasons;Lclub/iananderson/seasonhud/impl/season/components/SubSeasons;Lclub/iananderson/seasonhud/client/gui/ShowDay;JIZ)Lnet/minecraft/network/chat/Component;",
            at = @At("HEAD"), cancellable = true)
    private static void society$weeksPreview(Seasons season, SubSeasons subSeasons, ShowDay showDay, long date, int duration,
                                             boolean subSeason, CallbackInfoReturnable<Component> cir) {
        Minecraft minecraft = Minecraft.getInstance();
        if (showDay != ShowDay.NONE && minecraft.level != null) {
            cir.setReturnValue(SeasonText.hud(minecraft.level, season == Seasons.WET || season == Seasons.DRY));
        }
    }
}
