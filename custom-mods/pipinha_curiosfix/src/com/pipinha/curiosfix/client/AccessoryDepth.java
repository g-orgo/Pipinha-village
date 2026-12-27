package com.pipinha.curiosfix.client;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.mojang.logging.LogUtils;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.slf4j.Logger;

/**
 * How far from the center of the head or the body an accessory has to sit to stay in front of the clothes.
 * Distances are in blocks (one model pixel is 1/16).
 */
public final class AccessoryDepth {

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Set<Item> LOGGED = new HashSet<>();

    private static final float HEAD_HALF_DEPTH = 4.0F;
    private static final float BODY_HALF_DEPTH = 2.0F;
    /** Second layer of the player skin (hat and jacket). */
    private static final float SKIN_LAYER = 0.25F;
    private static final float LEGGINGS = 0.5F;
    private static final float ARMOR = 1.0F;
    /** Every Curios piece over the regular one grows by this much (see CuriosArmorLayer). */
    private static final float EXTRA_PIECE = 0.25F;
    private static final float GAP = 0.15F;

    private AccessoryDepth() {
    }

    /** Distance from the center of the head or body to just outside everything worn there. */
    public static float front(LivingEntity entity, boolean head) {
        EquipmentSlot slot = head ? EquipmentSlot.HEAD : EquipmentSlot.CHEST;
        int layers = CuriosArmorLayer.visiblePieces(entity, slot).size();
        if (!entity.getItemBySlot(slot).isEmpty()) {
            layers++;
        }
        float clothes = SKIN_LAYER;
        if (layers > 0) {
            clothes = ARMOR + EXTRA_PIECE * (layers - 1);
        } else if (!head && (!entity.getItemBySlot(EquipmentSlot.LEGS).isEmpty()
                || !CuriosArmorLayer.visiblePieces(entity, EquipmentSlot.LEGS).isEmpty())) {
            clothes = LEGGINGS;
        }
        return ((head ? HEAD_HALF_DEPTH : BODY_HALF_DEPTH) + clothes + GAP) / 16.0F;
    }

    /**
     * Moves an accessory that rests on the front or the back of the head or body out of the clothes.
     * One placed elsewhere (on top of the head, at its sides) keeps its place.
     */
    public static double outside(LivingEntity entity, boolean head, double z, ItemStack stack) {
        double surface = (head ? HEAD_HALF_DEPTH : BODY_HALF_DEPTH) / 16.0F;
        if (Math.abs(z) < surface * 0.9D) {
            return z;
        }
        double moved = Math.copySign(Math.max(Math.abs(z), front(entity, head)), z);
        if (LOGGED.add(stack.getItem())) {
            LOGGER.info("[CuriosFix/Accessory] drawing {} on the {} at depth {} (was {}) (first time)",
                    BuiltInRegistries.ITEM.getKey(stack.getItem()), head ? "head" : "body", moved, z);
        }
        return moved;
    }

    /** The worn piece, or the first Curios clothing of that slot when nothing is worn there. */
    public static ItemStack wornOrCurios(LivingEntity entity, EquipmentSlot slot, ItemStack worn) {
        if (!worn.isEmpty()) {
            return worn;
        }
        List<ItemStack> pieces = CuriosArmorLayer.visiblePieces(entity, slot);
        return pieces.isEmpty() ? worn : pieces.get(0);
    }
}
