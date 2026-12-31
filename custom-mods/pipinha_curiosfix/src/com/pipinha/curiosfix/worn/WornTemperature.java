package com.pipinha.curiosfix.worn;

import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import sfiomn.legendarysurvivaloverhaul.api.data.json.JsonTemperatureResistance;
import sfiomn.legendarysurvivaloverhaul.registry.AttributeRegistry;
import sfiomn.legendarysurvivaloverhaul.registry.TemperatureModifierRegistry;
import top.theillusivec4.curios.api.event.CurioAttributeModifierEvent;

/**
 * LSO heat and cold of clothing in a Curios slot. LSO counts the item there but not the coat sewn
 * into it, and names its modifiers after the item, so two equal hats counted once. Read straight
 * from LSO's data instead of the armor slot modifiers, which LSO leaves out while the client is
 * still joining. Only loaded when LSO is present.
 */
final class WornTemperature {

    private static final List<Holder<Attribute>> ATTRIBUTES = List.of(
            AttributeRegistry.HEATING_TEMPERATURE, AttributeRegistry.COOLING_TEMPERATURE,
            AttributeRegistry.HEAT_RESISTANCE, AttributeRegistry.COLD_RESISTANCE,
            AttributeRegistry.THERMAL_RESISTANCE);

    private WornTemperature() {
    }

    static boolean handles(Holder<Attribute> attribute) {
        return ATTRIBUTES.stream().anyMatch(own -> own.value() == attribute.value());
    }

    static void apply(CurioAttributeModifierEvent event) {
        JsonTemperatureResistance total = new JsonTemperatureResistance();
        total.add(TemperatureModifierRegistry.ITEM_ATTRIBUTE.get().getItemAttributes(event.getItemStack()));
        total.add(TemperatureModifierRegistry.COAT_ATTRIBUTE.get().getItemAttributes(event.getItemStack()));
        ATTRIBUTES.forEach(event::removeAttribute);
        add(event, AttributeRegistry.HEATING_TEMPERATURE, Math.max(total.temperature, 0.0F));
        add(event, AttributeRegistry.COOLING_TEMPERATURE, Math.min(total.temperature, 0.0F));
        add(event, AttributeRegistry.HEAT_RESISTANCE, total.heatResistance);
        add(event, AttributeRegistry.COLD_RESISTANCE, total.coldResistance);
        add(event, AttributeRegistry.THERMAL_RESISTANCE, total.thermalResistance);
    }

    private static void add(CurioAttributeModifierEvent event, Holder<Attribute> attribute, float value) {
        if (value != 0.0F) {
            event.addModifier(attribute, new AttributeModifier(
                    WornAttributes.idFor(event, attribute.unwrapKey().orElseThrow().location()), value,
                    AttributeModifier.Operation.ADD_VALUE));
        }
    }
}
