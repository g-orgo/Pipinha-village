package com.pipinha.society.shop;

import io.github.chakyl.societytrading.trading.ShopOffer;
import io.github.chakyl.societytrading.trading.ShopOffers;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The Mercantil discounts are extra trades beside the original one (tools/pack_tools/mercantil_discounts.py), told
 * apart by their trade id. A player with a discount sees only the discounted trade, which remembers the full price.
 */
public final class ShopDiscounts {
    private static final Pattern DISCOUNTED_ID = Pattern.compile("(.+)_mercantil_\\d+");

    private ShopDiscounts() {
    }

    /** Takes the originals of the discounted trades out of the offers a player sees. */
    public static void hideOriginals(ShopOffers visible) {
        Map<String, ShopOffer> discountedByOriginal = new HashMap<>();
        for (ShopOffer offer : visible) {
            Matcher matcher = DISCOUNTED_ID.matcher(offer.getTradeId());
            if (matcher.matches()) {
                discountedByOriginal.put(matcher.group(1), offer);
            }
        }
        if (discountedByOriginal.isEmpty()) {
            return;
        }
        visible.removeIf(original -> {
            ShopOffer discounted = discountedByOriginal.get(original.getTradeId());
            if (discounted == null) {
                return false;
            }
            ((DiscountedOffer) discounted).society$setFullPrice(original.getNumismaticsCost());
            return true;
        });
    }

    /** The price to strike through, or 0 when the offer has no discount. */
    public static int fullPrice(ShopOffer offer) {
        int fullPrice = ((DiscountedOffer) offer).society$getFullPrice();
        return fullPrice > offer.getNumismaticsCost() ? fullPrice : 0;
    }
}
