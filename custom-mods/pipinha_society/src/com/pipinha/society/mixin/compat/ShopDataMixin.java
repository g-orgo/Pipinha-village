package com.pipinha.society.mixin.compat;

import com.llamalad7.mixinextras.sugar.Local;
import com.pipinha.society.shop.ShopDiscounts;
import io.github.chakyl.societytrading.trading.RandomSetShopOffers;
import io.github.chakyl.societytrading.trading.ShopOffers;
import java.util.List;
import java.util.UUID;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Society Trading 1.2.12 looks up every shop of a custom selector by the selector's own id instead of the
 * shop id of the loop, so the Carpenter's building menus (building_shop, town_building_shop) opened empty.
 * Also keeps the original of a discounted trade out of the shop, see ShopDiscounts.
 */
@Pseudo
@Mixin(targets = "io.github.chakyl.societytrading.util.ShopData", remap = false)
public abstract class ShopDataMixin {
    @ModifyArg(
        method = "getCustomSelectorShops",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/resources/ResourceLocation;parse(Ljava/lang/String;)Lnet/minecraft/resources/ResourceLocation;",
            ordinal = 1
        )
    )
    private static String society$useShopId(String selectorShop, @Local(ordinal = 1) String shopId) {
        return "society_trading:" + shopId;
    }

    @Inject(method = "getFilteredTrades", at = @At("RETURN"))
    private static void society$hideOriginals(
        ShopOffers trades, List<RandomSetShopOffers> randomSets, Player player, UUID target,
        CallbackInfoReturnable<ShopOffers> cir
    ) {
        // Without a player every trade is visible, discounts of all tiers included.
        if (player != null) {
            ShopDiscounts.hideOriginals(cir.getReturnValue());
        }
    }
}
