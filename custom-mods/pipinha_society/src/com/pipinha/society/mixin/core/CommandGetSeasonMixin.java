package com.pipinha.society.mixin.core;

import com.pipinha.society.season.SeasonText;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import sereneseasons.command.CommandGetSeason;

@Mixin(value = CommandGetSeason.class, remap = false)
public abstract class CommandGetSeasonMixin {

    @Inject(method = "getSeason", at = @At("HEAD"), cancellable = true)
    private static void society$weeks(CommandSourceStack source, Level level, CallbackInfoReturnable<Integer> cir) {
        source.sendSuccess(() -> SeasonText.current(level), true);
        cir.setReturnValue(1);
    }
}
