package com.pipinha.curiosfix.wheel;

import java.util.ArrayList;
import java.util.List;

import com.mojang.logging.LogUtils;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingSwapItemsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import org.slf4j.Logger;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.event.CurioCanUnequipEvent;
import top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler;
import top.theillusivec4.curios.api.type.inventory.IDynamicStackHandler;

/**
 * Curios items in use from the hotbar, like items taken from a Create toolbox. The item stays in its
 * Curios slot and a hotbar slot holds the very same ItemStack object, so damage and use reach both.
 * While linked it can be moved from neither side. Every tick the pair is checked and at most one real
 * item is kept, so a mod that gets around the locks cannot duplicate it.
 */
public final class HandLinks {

    private static final Logger LOGGER = LogUtils.getLogger();

    /** Hotbar slot and the Curios slot whose item it shows. */
    public record Link(int hotbar, String slotId, int index) {

        static final Codec<Link> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.intRange(0, 8).fieldOf("hotbar").forGetter(Link::hotbar),
                Codec.STRING.fieldOf("slot").forGetter(Link::slotId),
                Codec.INT.fieldOf("index").forGetter(Link::index)).apply(instance, Link::new));
        static final StreamCodec<RegistryFriendlyByteBuf, Link> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Link::hotbar,
                ByteBufCodecs.STRING_UTF8, Link::slotId,
                ByteBufCodecs.VAR_INT, Link::index,
                Link::new);
    }

    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, "pipinha_curiosfix");

    /** Saved with the player and sent only to that player's client. Lists are never changed in place. */
    private static final AttachmentType<List<Link>> LINKS = AttachmentType.<List<Link>>builder(() -> List.of())
            .serialize(Link.CODEC.listOf(), links -> !links.isEmpty())
            .sync((holder, viewer) -> holder == viewer, Link.STREAM_CODEC.apply(ByteBufCodecs.list()))
            .build();

    /** The shared stack of each hotbar slot as of the last check. Not saved: null after loading. */
    private static final AttachmentType<ItemStack[]> SHARED =
            AttachmentType.<ItemStack[]>builder(() -> new ItemStack[9]).build();

    private HandLinks() {
    }

    public static void register(IEventBus modBus) {
        ATTACHMENTS.register("hand_links", () -> LINKS);
        ATTACHMENTS.register("hand_links_shared", () -> SHARED);
        ATTACHMENTS.register(modBus);
    }

    public static boolean isLocked(Player player, int hotbar) {
        for (Link link : player.getData(LINKS)) {
            if (link.hotbar() == hotbar) {
                return true;
            }
        }
        return false;
    }

    public static boolean hasLinks(Player player) {
        return !player.getData(LINKS).isEmpty();
    }

    public static boolean isLinked(Player player, String slotId, int index) {
        for (Link link : player.getData(LINKS)) {
            if (link.index() == index && link.slotId().equals(slotId)) {
                return true;
            }
        }
        return false;
    }

    /** Shows one Curios item in the selected hotbar slot, which must be empty or already show another one. */
    static void take(Player player, String slotId, int index) {
        reconcile(player);
        IDynamicStackHandler stacks = find(player, slotId, index);
        if (stacks == null || ClothingSlots.contains(slotId) || stacks.getStackInSlot(index).isEmpty() || isLinked(player, slotId, index)) {
            return;
        }
        Inventory inventory = player.getInventory();
        int hotbar = inventory.selected;
        List<Link> links = new ArrayList<>(player.getData(LINKS));
        // A linked item is also in its Curios slot, so it can be replaced. Without that slot the hotbar has the only copy.
        boolean replaced = links.removeIf(link -> link.hotbar() == hotbar
                && find(player, link.slotId(), link.index()) != null);
        if (!replaced && !inventory.getItem(hotbar).isEmpty()) {
            player.displayClientMessage(Component.translatable("message.pipinha_curiosfix.wheel.slot_taken"), true);
            return;
        }
        ItemStack stack = stacks.getStackInSlot(index);
        inventory.setItem(hotbar, stack);
        player.getData(SHARED)[hotbar] = stack;
        links.add(new Link(hotbar, slotId, index));
        player.setData(LINKS, List.copyOf(links));
        LOGGER.info("[CuriosFix/Wheel] took {}[{}] into hotbar {} replaced={}", slotId, index, hotbar, replaced);
    }

    /** Frees every linked hotbar slot. The items are already in their Curios slots. */
    static void returnAll(Player player) {
        reconcile(player);
        List<Link> links = player.getData(LINKS);
        if (links.isEmpty()) {
            return;
        }
        for (Link link : links) {
            // Without the Curios slot the hotbar has the only copy, so it stays there.
            if (find(player, link.slotId(), link.index()) != null) {
                player.getInventory().setItem(link.hotbar(), ItemStack.EMPTY);
            }
            player.getData(SHARED)[link.hotbar()] = null;
        }
        player.setData(LINKS, List.of());
        LOGGER.info("[CuriosFix/Wheel] returned {} linked hotbar item(s)", links.size());
    }

    private static IDynamicStackHandler find(Player player, String slotId, int index) {
        return CuriosApi.getCuriosInventory(player)
                .flatMap(inventory -> inventory.getStacksHandler(slotId))
                .filter(ICurioStacksHandler::isVisible)
                .map(ICurioStacksHandler::getStacks)
                .filter(stacks -> index >= 0 && index < stacks.getSlots())
                .orElse(null);
    }

    private static void reconcile(Player player) {
        List<Link> links = player.getData(LINKS);
        if (links.isEmpty()) {
            return;
        }
        List<Link> kept = new ArrayList<>();
        for (Link link : links) {
            if (check(player, link)) {
                kept.add(link);
            } else {
                player.getData(SHARED)[link.hotbar()] = null;
            }
        }
        if (kept.size() != links.size()) {
            player.setData(LINKS, List.copyOf(kept));
        }
    }

    /** Makes both slots hold one object again, or ends the link (false) with one real item left. */
    private static boolean check(Player player, Link link) {
        Inventory inventory = player.getInventory();
        ItemStack[] shared = player.getData(SHARED);
        int hotbar = link.hotbar();
        int index = link.index();
        IDynamicStackHandler stacks = find(player, link.slotId(), index);
        ItemStack stored = stacks == null ? ItemStack.EMPTY : stacks.getStackInSlot(index);
        ItemStack held = inventory.getItem(hotbar);
        ItemStack last = shared[hotbar];

        if (stacks == null && last == null) {
            // Loaded, but that Curios slot is not there yet: wait for it.
            return true;
        }
        if (held != stored) {
            if (last == null) {
                // Just loaded: the save has two copies of the item, the one in the hand counts.
                if (held.isEmpty() || !ItemStack.isSameItem(held, stored)) {
                    return false;
                }
                stacks.setStackInSlot(index, held);
            } else if (held == last) {
                // The Curios side changed: a rebuilt copy is shared again, anything else ends the link.
                if (stored.isEmpty() || !ItemStack.matches(stored, held)) {
                    inventory.setItem(hotbar, ItemStack.EMPTY);
                    return false;
                }
                held = stored;
                inventory.setItem(hotbar, held);
            } else if (stored == last) {
                // The hotbar side changed. Moved inside the inventory by another mod: put it back.
                int moved = last.isEmpty() ? -1 : indexOf(inventory, last);
                if (moved >= 0) {
                    inventory.setItem(moved, held);
                    inventory.setItem(hotbar, last);
                    held = last;
                } else if (!held.isEmpty() && stacks.isItemValid(index, held)) {
                    // Turned into another item in the hand, like a bucket that was filled.
                    stacks.setStackInSlot(index, held);
                } else {
                    stacks.setStackInSlot(index, ItemStack.EMPTY);
                    return false;
                }
            } else {
                return false;
            }
        }
        if (held.isEmpty()) {
            // Broken or used up.
            inventory.setItem(hotbar, ItemStack.EMPTY);
            if (stacks != null) {
                stacks.setStackInSlot(index, ItemStack.EMPTY);
            }
            return false;
        }
        shared[hotbar] = held;
        return true;
    }

    private static int indexOf(Inventory inventory, ItemStack stack) {
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            if (inventory.getItem(i) == stack) {
                return i;
            }
        }
        return -1;
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Pre event) {
        if (event.getEntity() instanceof ServerPlayer player && player.isAlive()) {
            reconcile(player);
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        reconcile(event.getEntity());
    }

    /**
     * After the listeners that charge durability from the hotbar on death, and before the drops, so
     * the item only counts in its Curios slot.
     */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            returnAll(player);
        }
    }

    @SubscribeEvent
    public static void onSwapHands(LivingSwapItemsEvent.Hands event) {
        if (event.getEntity() instanceof Player player && isLocked(player, player.getInventory().selected)) {
            event.setCanceled(true);
        }
    }

    /** After ToolSlots, which always lets items out. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onCanUnequip(CurioCanUnequipEvent event) {
        if (event.getSlotContext().entity() instanceof Player player && !event.getSlotContext().cosmetic()
                && isLinked(player, event.getSlotContext().identifier(), event.getSlotContext().index())) {
            event.setUnequipResult(TriState.FALSE);
        }
    }
}
