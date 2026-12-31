package com.pipinha.curiosfix.pendulum;

import com.alrex.parcool.common.item.misc.GrapplingHookItem;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.type.inventory.IDynamicStackHandler;

/**
 * The "pendulum_hook" Curios slot (data/pipinha_curiosfix/curios) for ParCool's grappling hook, which on its own
 * only works in the main hand. Only touched when ParCool is installed.
 */
public final class PendulumSlot {

    public static final String ID = "pendulum_hook";

    private PendulumSlot() {
    }

    public static boolean isWorn(Player player) {
        IDynamicStackHandler stacks = CuriosApi.getCuriosInventory(player)
                .flatMap(inventory -> inventory.getStacksHandler(ID))
                .map(handler -> handler.getStacks())
                .orElse(null);
        if (stacks == null) {
            return false;
        }
        for (int i = 0; i < stacks.getSlots(); i++) {
            ItemStack stack = stacks.getStackInSlot(i);
            if (stack.getItem() instanceof GrapplingHookItem) {
                return true;
            }
        }
        return false;
    }
}
