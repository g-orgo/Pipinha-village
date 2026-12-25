package com.pipinha.society.mixin.compat;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import com.pipinha.society.shop.PriceTag;
import com.pipinha.society.shop.ShopDiscounts;
import io.github.chakyl.societytrading.trading.ShopOffer;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Shows a discounted offer like a vanilla villager does: the full price struck through beside the new one. The price
 * is drawn before the item name, so it waits for the name to know how much room is left.
 */
@Pseudo
@Mixin(
    targets = {
        "io.github.chakyl.societytrading.screen.ShopScreen",
        "io.github.chakyl.societytrading.screen.ThinShopScreen",
        "io.github.chakyl.societytrading.screen.ImageShopScreen"
    },
    remap = false
)
public abstract class ShopScreenMixin {
    @WrapOperation(
        method = "render",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/gui/GuiGraphics;drawString(Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;IIIZ)I"
        )
    )
    private int society$holdDiscountedPrice(
        GuiGraphics graphics, Font font, Component price, int x, int y, int color, boolean shadow, Operation<Integer> draw,
        @Local ShopOffer offer, @Share("priceTag") LocalRef<PriceTag> priceTag
    ) {
        int fullPrice = ShopDiscounts.fullPrice(offer);
        if (fullPrice == 0) {
            return draw.call(graphics, font, price, x, y, color, shadow);
        }
        priceTag.set(new PriceTag(price, x, y, color, fullPrice, offer.getNumismaticsCost()));
        return x;
    }

    @WrapOperation(
        method = "render",
        at = @At(
            value = "INVOKE",
            target = "Lio/github/chakyl/societytrading/util/ScreenUtils;drawWordWrapShadow(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/FormattedText;IIII)V"
        )
    )
    private void society$drawDiscountedPrice(
        GuiGraphics graphics, Font font, FormattedText name, int x, int y, int lineWidth, int color, Operation<Void> draw,
        @Share("priceTag") LocalRef<PriceTag> priceTag
    ) {
        draw.call(graphics, font, name, x, y, lineWidth, color);
        PriceTag held = priceTag.get();
        if (held != null) {
            priceTag.set(null);
            int nameWidth = font.split(name, lineWidth).stream().mapToInt(font::width).max().orElse(0);
            held.draw(graphics, font, x + nameWidth);
        }
    }
}
