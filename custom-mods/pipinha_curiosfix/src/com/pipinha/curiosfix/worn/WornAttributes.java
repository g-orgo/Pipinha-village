package com.pipinha.curiosfix.worn;

import com.google.common.collect.Multimap;
import com.mojang.logging.LogUtils;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Equipable;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import org.slf4j.Logger;
import top.theillusivec4.curios.api.event.CurioAttributeModifierEvent;

/**
 * Clothing worn in a Curios slot gives the same attributes as in its armor slot: armor, toughness,
 * attribute enchantments and any attribute another mod adds to the piece. Curios alone only reads
 * its own attribute component, so a jacket with +2 armor gave nothing there.
 */
public final class WornAttributes {

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final boolean LSO = ModList.get().isLoaded("legendarysurvivaloverhaul");

    private WornAttributes() {
    }

    // Lowest: runs after LSO added its own Curios modifiers, which WornTemperature replaces.
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onCurioAttributes(CurioAttributeModifierEvent event) {
        ItemStack stack = event.getItemStack();
        Equipable equipable = Equipable.get(stack);
        if (equipable == null || equipable.getEquipmentSlot().getType() != EquipmentSlot.Type.HUMANOID_ARMOR) {
            return;
        }
        // What the item declares for Curios itself wins over its armor slot values.
        Multimap<Holder<Attribute>, AttributeModifier> own = event.getOriginalModifiers();
        stack.forEachModifier(equipable.getEquipmentSlot(), (attribute, modifier) -> {
            if (own.containsKey(attribute) || (LSO && WornTemperature.handles(attribute))) {
                return;
            }
            event.addModifier(attribute, new AttributeModifier(
                    idFor(event, modifier.id()), modifier.amount(), modifier.operation()));
        });
        if (LSO) {
            WornTemperature.apply(event);
        }
        logArmor(event);
    }

    /** One id per Curios slot, so the piece adds to the armor slot and to the other Curios slots. */
    static ResourceLocation idFor(CurioAttributeModifierEvent event, ResourceLocation source) {
        return ResourceLocation.fromNamespaceAndPath("pipinha_curiosfix",
                event.getId().getPath() + "/" + source.getNamespace() + "/" + source.getPath());
    }

    // Temporary: remove after the owner's test. Only runs when a piece is put on, taken off or resynced.
    private static void logArmor(CurioAttributeModifierEvent event) {
        if (event.getSlotContext().entity() instanceof ServerPlayer player) {
            LOGGER.info("[CuriosFix/Worn] {} {}: armor before the change {}, piece gives {}", event.getId(),
                    event.getItemStack().getItem(), player.getAttributeValue(Attributes.ARMOR), event.getModifiers());
        }
    }
}
