package com.pipinha.curiosfix.client;

import com.pipinha.curiosfix.glide.GlideJumpPayload;
import com.pipinha.curiosfix.glide.GliderSlot;
import com.pipinha.curiosfix.glide.ShownGlider;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import tictim.paraglider.ParagliderUtils;

/** Client side of {@link GliderSlot}: sends the jump key and puts the worn paraglider in the drawn hands. */
public final class GliderSlotClient {

    private static LocalPlayer lastPlayer;
    private static boolean lastHeld;

    private GliderSlotClient() {
    }

    /** The player's input instead of the key: menus and the free camera already keep it still. */
    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            lastPlayer = null;
            return;
        }
        boolean held = player.input.jumping;
        // A new entity (respawn, dimension change) always reports, the server may have kept the old state.
        if (player != lastPlayer || held != lastHeld) {
            lastPlayer = player;
            lastHeld = held;
            PacketDistributor.sendToServer(new GlideJumpPayload(held));
        }
    }

    /** Every player in view: the slot and the gliding state of the others are synced too. */
    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ShownGlider hands)) {
            return;
        }
        ItemStack worn = GliderSlot.inUse(event.getEntity());
        ItemStack shown = hands.pipinha$shownGlider();
        if (worn.isEmpty()) {
            if (!shown.isEmpty()) {
                hands.pipinha$showGlider(ItemStack.EMPTY);
            }
        } else if (!ItemStack.isSameItem(worn, shown)) {
            // A copy, so opening it changes neither the slot nor its icon.
            ItemStack open = worn.copy();
            ParagliderUtils.getCaps(open).setParagliding(open, true);
            hands.pipinha$showGlider(open);
        }
    }
}
