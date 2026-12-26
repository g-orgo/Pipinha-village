package com.pipinha.curiosfix.client.wheel;

import java.util.ArrayList;
import java.util.List;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.logging.LogUtils;
import com.pipinha.curiosfix.wheel.ClothingSlots;
import com.pipinha.curiosfix.wheel.CurioReturnPayload;
import com.pipinha.curiosfix.wheel.CurioTakePayload;
import com.pipinha.curiosfix.wheel.HandLinks;
import com.pipinha.curiosfix.wheel.HorseWhistlePayload;
import com.pipinha.curiosfix.wheel.ToolSlots;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.type.inventory.IDynamicStackHandler;

/** State of the Curios wheel: when it opens, what it lists, where the pointer is and what it picks. */
public final class CurioWheel {

    private static final Logger LOGGER = LogUtils.getLogger();

    public static final int PAGE_SIZE = 6;
    public static final float POINTER_LIMIT = 60F;
    private static final float DEAD_ZONE = 14F;
    /** Ticks the key must be held before "return all" shows up, so a quick tap returns nothing. */
    private static final int RETURN_DELAY = 5;

    /** Default Left Alt, shared with Free Look, which only works while riding a living entity. */
    public static final KeyMapping KEY = new KeyMapping("key.pipinha_curiosfix.curio_wheel",
            KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_LEFT_ALT, "key.categories.pipinha");

    /** One equipped item and the Curios slot it sits in. */
    public record Entry(String slotId, int index, ItemStack stack) {
    }

    private static List<Entry> entries = List.of();
    /** At least one Curios item is in the hotbar, in the hand or not. */
    private static boolean canReturn;
    private static int openTicks;
    private static boolean active;
    /** One opening per key press: a wheel closed by a screen stays closed until the key goes up. */
    private static boolean spent;
    private static int page;
    private static float pointerX;
    private static float pointerY;

    private CurioWheel() {
    }

    public static boolean isActive() {
        return active;
    }

    /** True from the opening until the key goes up, so the click that left the wheel opens nothing else. */
    static boolean isSpent() {
        return spent;
    }

    /** Called once per client tick. */
    public static void tick(Minecraft mc) {
        LocalPlayer player = mc.player;
        boolean held = KEY.isDown();
        if (active) {
            if (player == null || !canStayOpen(mc, player)) {
                active = false;
                return;
            }
            refresh(player);
            page = Math.min(page, pageCount() - 1);
            if (!held) {
                int hovered = hovered();
                LOGGER.info("[CuriosFix/Wheel] release: hovered={} canReturn={} returnHovered={} openTicks={}",
                        hovered, canReturn, returnHovered(), openTicks);
                if (hovered == whistleSlice()) {
                    PacketDistributor.sendToServer(new HorseWhistlePayload());
                } else if (hovered >= 0) {
                    Entry picked = pageEntries().get(hovered);
                    PacketDistributor.sendToServer(new CurioTakePayload(picked.slotId(), picked.index()));
                } else if (returnHovered()) {
                    PacketDistributor.sendToServer(new CurioReturnPayload());
                }
                active = false;
            } else {
                openTicks++;
            }
            return;
        }
        if (!held) {
            spent = false;
        } else if (!spent && player != null && canStayOpen(mc, player) && isIdle(mc, player)) {
            refresh(player);
            page = 0;
            open(mc);
        }
    }

    /** A right click while the wheel is open: closes it, and nothing happens when the key goes up. */
    static void leave() {
        LOGGER.info("[CuriosFix/Wheel] left with a right click");
        active = false;
    }

    private static void refresh(LocalPlayer player) {
        entries = collect(player);
        canReturn = HandLinks.hasLinks(player);
    }

    private static void open(Minecraft mc) {
        // Whatever else shares the key, or was held, lets go; only walking goes on.
        for (KeyMapping mapping : mc.options.keyMappings) {
            if (mapping != KEY && !isMovement(mapping)) {
                mapping.setDown(false);
            }
        }
        pointerX = 0F;
        pointerY = 0F;
        openTicks = 0;
        spent = true;
        active = true;
    }

    private static boolean canStayOpen(Minecraft mc, LocalPlayer player) {
        return mc.screen == null && mc.getOverlay() == null && mc.isWindowActive() && !mc.options.hideGui
                && player.isAlive() && !player.isSpectator() && !player.isSleeping()
                && !(player.getVehicle() instanceof LivingEntity);
    }

    private static boolean isIdle(Minecraft mc, LocalPlayer player) {
        // On ropes and ladders Alt is the rope camera lock; with a schematic it is Create's tool menu.
        return !PetWheel.isBusy() && !player.isUsingItem() && !mc.options.keyAttack.isDown() && !mc.options.keyUse.isDown()
                && !player.onClimbable()
                && !BuiltInRegistries.ITEM.getKey(player.getMainHandItem().getItem()).toString().equals("create:schematic");
    }

    /**
     * Equipped items not yet in the hotbar: tools first, then the other slots in Curios order.
     * Never the clothing slots nor the cosmetic stacks.
     */
    private static List<Entry> collect(LocalPlayer player) {
        List<Entry> tools = new ArrayList<>();
        List<Entry> others = new ArrayList<>();
        CuriosApi.getCuriosInventory(player).ifPresent(inventory -> inventory.getCurios().forEach((id, handler) -> {
            if (!handler.isVisible() || ClothingSlots.contains(id)) {
                return;
            }
            IDynamicStackHandler stacks = handler.getStacks();
            for (int i = 0; i < stacks.getSlots(); i++) {
                if (!stacks.getStackInSlot(i).isEmpty() && !HandLinks.isLinked(player, id, i)) {
                    (ToolSlots.ID.equals(id) ? tools : others).add(new Entry(id, i, stacks.getStackInSlot(i)));
                }
            }
        }));
        tools.addAll(others);
        return tools;
    }

    public static int page() {
        return page;
    }

    public static int pageCount() {
        return Math.max(1, (entries.size() + PAGE_SIZE - 1) / PAGE_SIZE);
    }

    public static List<Entry> pageEntries() {
        return entries.subList(page * PAGE_SIZE, Math.min(entries.size(), (page + 1) * PAGE_SIZE));
    }

    /** The last slice of every page calls the horse, so the wheel opens even with nothing equipped. */
    public static int whistleSlice() {
        return pageEntries().size();
    }

    /** True while the center of the wheel offers to return all items. */
    public static boolean showsReturn() {
        return active && canReturn && openTicks >= RETURN_DELAY;
    }

    /** True while releasing the key would return all items: the pointer rests at the center. */
    public static boolean returnHovered() {
        return showsReturn() && Math.hypot(pointerX, pointerY) < DEAD_ZONE;
    }

    public static void scroll(double delta) {
        if (delta != 0D) {
            page = Math.floorMod(page + (delta > 0D ? -1 : 1), pageCount());
        }
    }

    /** Moves the pointer by a mouse delta in GUI pixels, kept inside a circle. */
    public static void movePointer(double dx, double dy) {
        pointerX += (float) dx;
        pointerY += (float) dy;
        float length = (float) Math.hypot(pointerX, pointerY);
        if (length > POINTER_LIMIT) {
            pointerX *= POINTER_LIMIT / length;
            pointerY *= POINTER_LIMIT / length;
        }
    }

    /** Slice under the pointer (an item of the page or whistleSlice), or -1 near the center. Slice 0 is at the top. */
    public static int hovered() {
        int count = whistleSlice() + 1;
        if (Math.hypot(pointerX, pointerY) < DEAD_ZONE) {
            return -1;
        }
        double turn = (Math.atan2(pointerY, pointerX) + Math.PI / 2D) / (Math.PI * 2D);
        return Math.floorMod((int) Math.floor(turn * count + 0.5D), count);
    }

    /** True for keys that must not react while the wheel is open. */
    public static boolean blocks(KeyMapping mapping) {
        return active && mapping != KEY && !isMovement(mapping);
    }

    static boolean isMovement(KeyMapping mapping) {
        Options options = Minecraft.getInstance().options;
        return mapping == options.keyUp || mapping == options.keyDown || mapping == options.keyLeft
                || mapping == options.keyRight || mapping == options.keyJump || mapping == options.keyShift
                || mapping == options.keySprint;
    }
}
