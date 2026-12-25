package com.pipinha.curiosfix.wheel;

import java.util.Collections;

import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.event.CurioCanEquipEvent;
import top.theillusivec4.curios.api.event.CurioCanUnequipEvent;

/**
 * Rules of the six "tools" Curios slots (data/pipinha_curiosfix/curios), a second hotbar.
 * They hold any item, but only as storage: Curios keeps them inactive, so a ring or a relic stored
 * there gives no effect and is not drawn on the player. The slot type itself matches no item
 * (validator curios:none), otherwise every item in the game would get a "Slot: Tools" tooltip and
 * count as a Curios item for other mods; the equip event below is what lets items in.
 */
public final class ToolSlots {

    public static final String ID = "tools";

    private ToolSlots() {
    }

    @SubscribeEvent
    public static void onCanEquip(CurioCanEquipEvent event) {
        if (ID.equals(event.getSlotContext().identifier())) {
            event.setEquipResult(TriState.TRUE);
        }
    }

    @SubscribeEvent
    public static void onCanUnequip(CurioCanUnequipEvent event) {
        if (ID.equals(event.getSlotContext().identifier())) {
            event.setUnequipResult(TriState.TRUE);
        }
    }

    /** Runs before the Curios tick (EntityTickEvent.Post), on both sides: new handlers start active. */
    @SubscribeEvent
    public static void onEntityTick(EntityTickEvent.Pre event) {
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }
        CuriosApi.getCuriosInventory(player).flatMap(inventory -> inventory.getStacksHandler(ID)).ifPresent(handler -> {
            if (handler.getActiveStates().contains(true)) {
                Collections.fill(handler.getActiveStates(), false);
            }
            if (handler.getRenders().contains(true)) {
                Collections.fill(handler.getRenders(), false);
            }
        });
    }
}
