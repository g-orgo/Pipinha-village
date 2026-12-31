package com.pipinha.curiosfix.wheel;

import java.util.ArrayList;
import java.util.List;

import com.mojang.logging.LogUtils;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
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
 * A sleeping bag leaves the inventory while it is placed; when picked up again it is linked as before.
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

    /** A placed sleeping bag and the link it had. */
    private record PlacedBag(Link link, Item item) {

        static final Codec<PlacedBag> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Link.CODEC.fieldOf("link").forGetter(PlacedBag::link),
                BuiltInRegistries.ITEM.byNameCodec().fieldOf("item").forGetter(PlacedBag::item)).apply(instance, PlacedBag::new));
    }

    private static final TagKey<Item> SLEEPING_BAGS =
            TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("comforts", "sleeping_bags"));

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

    /** The item of each shared stack, since a used up stack no longer tells what it was. Not saved. */
    private static final AttachmentType<Item[]> SHARED_ITEMS =
            AttachmentType.<Item[]>builder(() -> new Item[9]).build();

    /** Saved, so a bag left on the ground is still known after loading. Lists are never changed in place. */
    private static final AttachmentType<List<PlacedBag>> PLACED_BAGS =
            AttachmentType.<List<PlacedBag>>builder(() -> List.of())
                    .serialize(PlacedBag.CODEC.listOf(), bags -> !bags.isEmpty())
                    .build();

    private HandLinks() {
    }

    public static void register(IEventBus modBus) {
        ATTACHMENTS.register("hand_links", () -> LINKS);
        ATTACHMENTS.register("hand_links_shared", () -> SHARED);
        ATTACHMENTS.register("hand_links_shared_items", () -> SHARED_ITEMS);
        ATTACHMENTS.register("hand_links_placed_bags", () -> PLACED_BAGS);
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

    /** First empty slot, hotbar before the rest of the inventory, or -1. Armor and offhand do not count. */
    private static int freeSlot(Player player) {
        for (int i = 0; i < Inventory.INVENTORY_SIZE; i++) {
            if (player.getInventory().getItem(i).isEmpty() && !isLocked(player, i)) {
                return i;
            }
        }
        return -1;
    }

    /**
     * Shows one Curios item in the selected hotbar slot. An item of the player's own that is there moves
     * to a free slot; one from Curios goes back to being only in its slot.
     */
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
        ItemStack occupant = inventory.getItem(hotbar);
        if (!replaced && !occupant.isEmpty()) {
            if (isLocked(player, hotbar)) {
                player.displayClientMessage(Component.translatable("message.pipinha_curiosfix.wheel.slot_taken"), true);
                return;
            }
            int free = freeSlot(player);
            if (free < 0) {
                player.displayClientMessage(Component.translatable("message.pipinha_curiosfix.wheel.inventory_full"), true);
                return;
            }
            // The slot is set directly, so the item is never equipped nor sent to Curios. The hotbar slot is filled below.
            inventory.setItem(free, occupant);
            LOGGER.info("[CuriosFix/Wheel] moved {} from hotbar {} to inventory {}", occupant, hotbar, free);
        }
        ItemStack stack = stacks.getStackInSlot(index);
        inventory.setItem(hotbar, stack);
        share(player, hotbar, stack);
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
            unshare(player, link.hotbar());
        }
        player.setData(LINKS, List.of());
        LOGGER.info("[CuriosFix/Wheel] returned {} linked hotbar item(s)", links.size());
    }

    /**
     * Called with every stack about to enter the inventory: a placed sleeping bag goes back to its Curios
     * slot, and to its hotbar slot if that is still free. Takes one item from the stack, or none.
     */
    public static void takeBackBag(ServerPlayer player, ItemStack incoming) {
        List<PlacedBag> bags = player.getData(PLACED_BAGS);
        if (bags.isEmpty() || !incoming.is(SLEEPING_BAGS) || !player.isAlive()) {
            return;
        }
        for (PlacedBag bag : bags) {
            if (!incoming.is(bag.item())) {
                continue;
            }
            Link link = bag.link();
            IDynamicStackHandler stacks = find(player, link.slotId(), link.index());
            if (stacks == null) {
                continue;
            }
            List<PlacedBag> left = new ArrayList<>(bags);
            left.remove(bag);
            player.setData(PLACED_BAGS, List.copyOf(left));
            if (!stacks.getStackInSlot(link.index()).isEmpty() || !stacks.isItemValid(link.index(), incoming)) {
                LOGGER.info("[CuriosFix/Wheel] {}[{}] was filled, sleeping bag picked up as usual", link.slotId(), link.index());
                return;
            }
            ItemStack stack = incoming.split(1);
            stacks.setStackInSlot(link.index(), stack);
            boolean linked = player.getInventory().getItem(link.hotbar()).isEmpty() && !isLocked(player, link.hotbar());
            if (linked) {
                player.getInventory().setItem(link.hotbar(), stack);
                share(player, link.hotbar(), stack);
                List<Link> links = new ArrayList<>(player.getData(LINKS));
                links.add(link);
                player.setData(LINKS, List.copyOf(links));
            }
            LOGGER.info("[CuriosFix/Wheel] sleeping bag back in {}[{}] hotbar {} linked={}",
                    link.slotId(), link.index(), link.hotbar(), linked);
            return;
        }
    }

    /** Called when a link ends, before its shared data is cleared. */
    private static void rememberPlacedBag(Player player, Link link) {
        Item item = player.getData(SHARED_ITEMS)[link.hotbar()];
        IDynamicStackHandler stacks = find(player, link.slotId(), link.index());
        if (item == null || !item.builtInRegistryHolder().is(SLEEPING_BAGS) || stacks == null
                || !stacks.getStackInSlot(link.index()).isEmpty()
                || !player.getInventory().getItem(link.hotbar()).isEmpty()) {
            return;
        }
        List<PlacedBag> bags = new ArrayList<>(player.getData(PLACED_BAGS));
        bags.removeIf(bag -> bag.link().index() == link.index() && bag.link().slotId().equals(link.slotId()));
        bags.add(new PlacedBag(link, item));
        player.setData(PLACED_BAGS, List.copyOf(bags));
        LOGGER.info("[CuriosFix/Wheel] sleeping bag placed from {}[{}] hotbar {}", link.slotId(), link.index(), link.hotbar());
    }

    private static void share(Player player, int hotbar, ItemStack stack) {
        player.getData(SHARED)[hotbar] = stack;
        player.getData(SHARED_ITEMS)[hotbar] = stack.getItem();
    }

    private static void unshare(Player player, int hotbar) {
        player.getData(SHARED)[hotbar] = null;
        player.getData(SHARED_ITEMS)[hotbar] = null;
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
                rememberPlacedBag(player, link);
                unshare(player, link.hotbar());
            }
        }
        if (kept.size() != links.size()) {
            player.setData(LINKS, List.copyOf(kept));
        }
    }

    /** Makes both slots hold one object again, or ends the link (false) with one real item left. */
    private static boolean check(Player player, Link link) {
        Inventory inventory = player.getInventory();
        int hotbar = link.hotbar();
        int index = link.index();
        IDynamicStackHandler stacks = find(player, link.slotId(), index);
        ItemStack stored = stacks == null ? ItemStack.EMPTY : stacks.getStackInSlot(index);
        ItemStack held = inventory.getItem(hotbar);
        ItemStack last = player.getData(SHARED)[hotbar];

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
        share(player, hotbar, held);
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
