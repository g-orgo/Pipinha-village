package com.pipinha.curiosfix.client;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;

import com.mojang.logging.LogUtils;
import net.minecraft.client.model.HumanoidArmorModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Equipable;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.slf4j.Logger;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.client.CuriosRendererRegistry;
import top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler;
import top.theillusivec4.curios.api.type.inventory.IDynamicStackHandler;

/**
 * Makes Curios wearables an extra layer on top of the regular armor instead of a replacement.
 * <ul>
 * <li>Simple Hats cancels the helmet render while a hat is visible in a Curios slot. During the armor
 * layer pass this class reports "no hat" to Simple Hats, so the helmet is drawn and the hat layer still
 * draws the hat on top.</li>
 * <li>Clothing (ArmorItem) in any Curios slot has no Curios renderer, so it was invisible. The armor
 * layer now draws it after the regular pieces, with a slightly larger model when a piece is already worn
 * in that slot, so all of them show without z-fighting.</li>
 * <li>Layers that only look at the equipped helmet (vanilla head items, conductor caps) run once more
 * for each Curios piece, through the same override.</li>
 * </ul>
 * Rendering runs on the render thread only, so plain static state is enough.
 */
public final class CuriosArmorLayer {

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String PREFIX = "[CuriosFix/Armor] ";

    /** Armor slots whose model and texture Curios clothing can use, whatever Curios slot it sits in. */
    public static final EquipmentSlot[] ARMOR_SLOTS =
            {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    /** Vanilla armor uses 1.0, and 0.5 for the leggings; every extra layer grows by this much. */
    private static final float LAYER_STEP = 0.25F;
    /** Growth of each extra head piece, for models that ignore the armor model. */
    private static final float HEAD_STEP = 0.03F;

    private static LivingEntity armorPassEntity;
    private static MultiBufferSource armorPassBuffer;
    private static LivingEntity overrideEntity;
    private static EquipmentSlot overrideSlot;
    private static ItemStack overrideStack;

    private static final Map<Float, HumanoidModel<LivingEntity>> LAYER_MODELS = new HashMap<>();
    private static final Set<Item> LOGGED_PIECES = new HashSet<>();
    private static boolean loggedHat;
    private static boolean loggedBuffer;

    private CuriosArmorLayer() {
    }

    public static void beginArmorPass(LivingEntity entity, MultiBufferSource buffer) {
        armorPassEntity = entity;
        armorPassBuffer = buffer;
    }

    public static void endArmorPass() {
        armorPassEntity = null;
        armorPassBuffer = null;
        clearOverride();
    }

    /** The buffer the current armor layer draws to (the shadow one in the Iris shadow pass), or null outside it. */
    public static MultiBufferSource armorPassBuffer(MultiBufferSource main) {
        if (armorPassBuffer != null && armorPassBuffer != main && !loggedBuffer) {
            loggedBuffer = true;
            LOGGER.info(PREFIX + "Etcetera armor kept in the layer buffer {} instead of the main one (first time)",
                    armorPassBuffer.getClass().getName());
        }
        return armorPassBuffer;
    }

    /** True while the armor layer of this entity is rendering: Simple Hats must not hide the helmet. */
    public static boolean hideHatFromArmorLayer(LivingEntity entity) {
        boolean hide = entity != null && entity == armorPassEntity;
        if (hide && !loggedHat) {
            loggedHat = true;
            LOGGER.info(PREFIX + "Simple Hats helmet hiding bypassed during the armor layer (first time)");
        }
        return hide;
    }

    public static void setOverride(LivingEntity entity, EquipmentSlot slot, ItemStack stack) {
        overrideEntity = entity;
        overrideSlot = slot;
        overrideStack = stack;
    }

    public static void clearOverride() {
        overrideEntity = null;
        overrideSlot = null;
        overrideStack = null;
    }

    /** The Curios piece being drawn in place of the equipped item, or null outside the extra pass. */
    public static ItemStack overrideFor(LivingEntity entity, EquipmentSlot slot) {
        if (overrideStack != null && entity == overrideEntity && slot == overrideSlot) {
            return overrideStack;
        }
        return null;
    }

    /**
     * Visible stacks of every Curios slot that match, in slot order. Mirrors Curios' own layer: the
     * cosmetic stack always shows, the regular stack only when its render toggle is on.
     */
    static List<ItemStack> visibleStacks(LivingEntity entity, Predicate<ItemStack> filter) {
        List<ItemStack> found = new ArrayList<>();
        CuriosApi.getCuriosInventory(entity).ifPresent(inventory -> {
            for (ICurioStacksHandler handler : inventory.getCurios().values()) {
                IDynamicStackHandler stacks = handler.getStacks();
                IDynamicStackHandler cosmetics = handler.getCosmeticStacks();
                NonNullList<Boolean> renders = handler.getRenders();
                for (int i = 0; i < stacks.getSlots(); i++) {
                    ItemStack stack = i < cosmetics.getSlots() ? cosmetics.getStackInSlot(i) : ItemStack.EMPTY;
                    if (stack.isEmpty() && (i >= renders.size() || renders.get(i))) {
                        stack = stacks.getStackInSlot(i);
                    }
                    if (!stack.isEmpty() && filter.test(stack)) {
                        found.add(stack);
                    }
                }
            }
        });
        return found;
    }

    /**
     * Visible clothing of one armor slot. Items with their own Curios renderer (Beachparty rings, Touhou
     * hats and others) are left to that renderer.
     */
    public static List<ItemStack> visiblePieces(LivingEntity entity, EquipmentSlot armorSlot) {
        List<ItemStack> pieces = visibleStacks(entity, stack -> stack.getItem() instanceof ArmorItem armor
                && armor.getEquipmentSlot() == armorSlot
                && CuriosRendererRegistry.getRenderer(stack.getItem()).isEmpty());
        pieces.forEach(piece -> logPiece(piece, armorSlot));
        return pieces;
    }

    /**
     * Visible head items that are not armor and that only the vanilla head layer draws, like the farmer's
     * hat and the coconut helmet. Simple Hats draws its own.
     */
    public static List<ItemStack> visibleHeadItems(LivingEntity entity) {
        List<ItemStack> pieces = visibleStacks(entity, stack -> {
            Equipable equipable = Equipable.get(stack);
            return equipable != null && equipable.getEquipmentSlot() == EquipmentSlot.HEAD
                    && !(stack.getItem() instanceof ArmorItem)
                    && CuriosRendererRegistry.getRenderer(stack.getItem()).isEmpty()
                    && !BuiltInRegistries.ITEM.getKey(stack.getItem()).getNamespace().equals("simplehats");
        });
        pieces.forEach(piece -> logPiece(piece, EquipmentSlot.HEAD));
        return pieces;
    }

    public static boolean hasVisible(LivingEntity entity, Predicate<ItemStack> filter) {
        return !visibleStacks(entity, filter).isEmpty();
    }

    private static void logPiece(ItemStack piece, EquipmentSlot armorSlot) {
        if (LOGGED_PIECES.add(piece.getItem())) {
            LOGGER.info(PREFIX + "drawing {} from Curios as an extra {} layer (first time)",
                    BuiltInRegistries.ITEM.getKey(piece.getItem()), armorSlot.getName());
        }
    }

    /** Scale around the neck that keeps the extra head piece number "index" (from 0) off the ones below it. */
    public static float headScale(int index) {
        return 1.0F + HEAD_STEP * index;
    }

    /** Armor model one step larger per layer above the vanilla one of that slot. */
    public static HumanoidModel<LivingEntity> layerModel(EquipmentSlot slot, int layer) {
        float base = slot == EquipmentSlot.LEGS ? 0.5F : 1.0F;
        return LAYER_MODELS.computeIfAbsent(base + LAYER_STEP * layer, size -> new HumanoidArmorModel<>(LayerDefinition
                .create(HumanoidArmorModel.createBodyLayer(new CubeDeformation(size)), 64, 32)
                .bakeRoot()));
    }
}
