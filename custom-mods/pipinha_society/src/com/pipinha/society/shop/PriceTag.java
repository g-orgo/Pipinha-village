package com.pipinha.society.shop;

import io.github.chakyl.societytrading.util.ShopData;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/** The price of a discounted offer, where Society Trading would draw it, and the full price it replaces. */
public record PriceTag(Component price, int x, int y, int color, int fullPrice, int newPrice) {
    private static final int FULL_PRICE_COLOR = 0xB8A8A0;
    private static final int GAP = 4;
    // Society Trading draws a two line name from 4 pixels above a single line one, 9 pixels apart.
    private static final int FIRST_LINE = -4;
    private static final int SECOND_LINE = 5;

    /** Side by side when the item name leaves room for both, or else the full price above the new one. */
    public void draw(GuiGraphics graphics, Font font, int nameEnd) {
        Component struck = Component.literal(ShopData.formatPrice(String.valueOf(this.fullPrice)))
                .withStyle(ChatFormatting.STRIKETHROUGH);
        int struckWidth = font.width(struck);
        int besideX = this.x - GAP - struckWidth;
        if (besideX >= nameEnd + GAP) {
            graphics.drawString(font, struck, besideX, this.y, FULL_PRICE_COLOR, true);
            graphics.drawString(font, this.price, this.x, this.y, this.color, true);
            return;
        }
        // Both numbers end at the same column, the coin stays to the right of the new one.
        int digitsEnd = this.x + font.width(ShopData.formatPrice(String.valueOf(this.newPrice)));
        graphics.drawString(font, struck, digitsEnd - struckWidth, this.y + FIRST_LINE, FULL_PRICE_COLOR, true);
        graphics.drawString(font, this.price, this.x, this.y + SECOND_LINE, this.color, true);
    }
}
