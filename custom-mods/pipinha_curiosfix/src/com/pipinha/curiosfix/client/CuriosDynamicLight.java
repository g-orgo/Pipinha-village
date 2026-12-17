package com.pipinha.curiosfix.client;

import com.mojang.logging.LogUtils;
import dev.lambdaurora.lambdynlights.api.DynamicLightHandlers;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandlerModifiable;
import org.slf4j.Logger;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.type.capability.ICuriosItemHandler;
import toni.sodiumdynamiclights.SodiumDynamicLights;

import java.util.Optional;

/**
 * Makes items equipped in Curios slots (a lantern in the charm slot) light up the player like a held
 * item, through Sodium Dynamic Lights. Radiant Gear did this on 1.20.1 and has no 1.21.1 port.
 * Only loaded when Sodium Dynamic Lights is present.
 */
public final class CuriosDynamicLight {

    private static final Logger LOGGER = LogUtils.getLogger();
    private static boolean loggedFirstLight;

    private CuriosDynamicLight() {
    }

    public static void register() {
        // Sodium Dynamic Lights combines this with its own handlers (max of all), held items included.
        DynamicLightHandlers.registerDynamicLightHandler(EntityType.PLAYER, CuriosDynamicLight::luminance);
        LOGGER.info("[CuriosFix/Light] Curios light handler registered for players");
    }

    private static int luminance(Player player) {
        Optional<ICuriosItemHandler> inventory = CuriosApi.getCuriosInventory(player);
        if (inventory.isEmpty()) {
            return 0;
        }
        boolean submerged = player.isEyeInFluid(FluidTags.WATER);
        IItemHandlerModifiable equipped = inventory.get().getEquippedCurios();
        int best = 0;
        ItemStack source = ItemStack.EMPTY;
        for (int slot = 0; slot < equipped.getSlots() && best < 15; slot++) {
            ItemStack stack = equipped.getStackInSlot(slot);
            if (stack.isEmpty()) {
                continue;
            }
            int light = SodiumDynamicLights.getLuminanceFromItemStack(stack, submerged);
            if (light > best) {
                best = light;
                source = stack;
            }
        }
        if (best > 0 && !loggedFirstLight) {
            loggedFirstLight = true;
            LOGGER.info("[CuriosFix/Light] first Curios light: {} gives {} to {}", source.getItem(), best,
                    player.getName().getString());
        }
        return best;
    }
}
