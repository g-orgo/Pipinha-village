package com.pipinha.curiosfix.client;

import java.util.List;

import com.mojang.logging.LogUtils;
import fonnymunkey.simplehats.common.item.HatItem;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.slf4j.Logger;

/** Visible Simple Hats in Curios besides the one Simple Hats draws. Only loaded when that mod is present. */
public final class ExtraHats {

    private static final Logger LOGGER = LogUtils.getLogger();
    private static boolean logged;

    private ExtraHats() {
    }

    public static List<ItemStack> after(LivingEntity entity, ItemStack drawn) {
        List<ItemStack> hats = CuriosArmorLayer.visibleStacks(entity,
                stack -> stack != drawn && stack.getItem() instanceof HatItem);
        if (!hats.isEmpty() && !logged) {
            logged = true;
            LOGGER.info("[CuriosFix/Armor] drawing {} more hat(s) besides {} (first time)", hats.size(), drawn);
        }
        return hats;
    }
}
