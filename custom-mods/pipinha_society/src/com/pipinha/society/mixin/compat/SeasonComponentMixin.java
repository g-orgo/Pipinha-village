package com.pipinha.society.mixin.compat;

import club.iananderson.seasonhud.impl.minimap.mods.ftbchunks.SeasonComponent;
import club.iananderson.seasonhud.impl.season.CurrentFertility;
import club.iananderson.seasonhud.impl.season.CurrentSeason;
import dev.ftb.mods.ftbchunks.api.client.minimap.MinimapContext;
import dev.ftb.mods.ftbchunks.api.client.minimap.MinimapInfoComponent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** The week and the season do not fit side by side under the minimap, on the edge of the screen: the line breaks at the comma. */
@Mixin(value = SeasonComponent.class, remap = false)
public abstract class SeasonComponentMixin implements MinimapInfoComponent {

    @Unique
    private static final int SOCIETY$WIDTH = 96;
    @Unique
    private static final int SOCIETY$LINE = 11;

    @Unique
    private static Component society$fit(Font font, Component text) {
        if (font.width(text) <= SOCIETY$WIDTH) {
            return text;
        }
        MutableComponent broken = Component.empty();
        text.visit((style, part) -> {
            broken.append(Component.literal(part.replace(", ", ",\n")).withStyle(style));
            return Optional.empty();
        }, Style.EMPTY);
        return broken;
    }

    @Unique
    private static List<FormattedCharSequence> society$lines(Minecraft minecraft) {
        List<FormattedCharSequence> lines =
                new ArrayList<>(minecraft.font.split(society$fit(minecraft.font, CurrentSeason.getInstance(minecraft).getHudText()), SOCIETY$WIDTH));
        CurrentFertility fertility = CurrentFertility.getInstance(minecraft);
        if (fertility.shouldDrawNewLine()) {
            lines.add(fertility.getMinimapText().getVisualOrderText());
        }
        return lines;
    }

    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void society$wrap(MinimapContext context, GuiGraphics graphics, Font font, CallbackInfo ci) {
        int y = 0;
        for (FormattedCharSequence line : society$lines(context.minecraft())) {
            graphics.drawString(font, line, -font.width(line) / 2, y, -1, true);
            y += SOCIETY$LINE;
        }
        ci.cancel();
    }

    @Inject(method = "height", at = @At("HEAD"), cancellable = true)
    private void society$height(MinimapContext context, CallbackInfoReturnable<Integer> cir) {
        cir.setReturnValue(computeLineHeight(context.minecraft(), society$lines(context.minecraft()).size()) + 1);
    }
}
