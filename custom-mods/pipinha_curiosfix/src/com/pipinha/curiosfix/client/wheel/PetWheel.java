package com.pipinha.curiosfix.client.wheel;

import com.mojang.logging.LogUtils;
import com.pipinha.curiosfix.wheel.WheelSounds;
import dev.latvian.mods.kubejs.net.SendDataFromClientPayload;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.network.PacketDistributor;
import org.slf4j.Logger;

/**
 * State of the pet wheel. Holding Shift + use on an own pet opens it; a quick tap is given back to the
 * game, so Carry On still picks the animal up. The wheel stays while either of the two is held and picks
 * when both are up, so use can be let go and pressed again, with Shift held, to leave. The orders run in kubejs/server_scripts/entities/petModeWheel.js.
 */
public final class PetWheel {

    static final Logger LOGGER = LogUtils.getLogger();
    static final int SLICES = 6;
    /** Ticks the button must be held before the wheel opens. */
    private static final int HOLD_TICKS = 5;
    private static final double KEEP_RANGE = 16D;
    private static final float DEAD_ZONE = 22F;
    /** How far the pointer must go before anything is highlighted, so a wheel opened just to look picks nothing. */
    private static final float WAKE_DISTANCE = 8F;
    private static final String CHANNEL = "society.pet_wheel";

    private enum State { IDLE, PENDING, OPEN, DRAIN }

    private static State state = State.IDLE;
    private static LivingEntity pet;
    private static int ticks;
    private static float pointerX;
    private static float pointerY;
    private static boolean pointerMoved;
    private static boolean useBefore;
    private static boolean attackBefore;

    static int hearts;
    static int mode;

    private PetWheel() {
    }

    public static boolean isOpen() {
        return state == State.OPEN;
    }

    /** From the first press until both buttons are free again, the attack aim included. */
    static boolean isBusy() {
        return state != State.IDLE || PetAim.isActive();
    }

    static LivingEntity pet() {
        return pet;
    }

    /** Before the game reads its keys. */
    static void tick(Minecraft mc) {
        LocalPlayer player = mc.player;
        if (player == null) {
            state = State.IDLE;
            pet = null;
            PetAim.stop();
            return;
        }
        Options options = mc.options;
        boolean use = PetRules.isHeld(options.keyUse);
        boolean attack = PetRules.isHeld(options.keyAttack);
        boolean usePressed = use && !useBefore;
        boolean attackPressed = attack && !attackBefore;
        useBefore = use;
        attackBefore = attack;
        if (PetAim.isActive() && state == State.IDLE) {
            PetAim.tick(player, attackPressed, usePressed);
            if (canPlay(mc, player)) {
                swallowButtons(options);
            }
            return;
        }
        switch (state) {
            case IDLE -> {
                if (usePressed && !attack && options.keyShift.isDown() && canPlay(mc, player)
                        && !player.isUsingItem() && !CurioWheel.isSpent()
                        && PetRules.pick(player, null) instanceof LivingEntity picked && PetRules.isOwnPet(player, picked)) {
                    pet = picked;
                    ticks = 0;
                    state = State.PENDING;
                    PetRules.swallow(options.keyUse);
                }
            }
            case PENDING -> {
                if (!canStay(mc, player)) {
                    drain();
                } else if (!use || !options.keyShift.isDown()) {
                    LOGGER.info("[PetWheel] tap: {}", pet.getType());
                    state = State.IDLE;
                    KeyMapping.click(options.keyUse.getKey());
                } else {
                    PetRules.swallow(options.keyUse);
                    if (++ticks >= HOLD_TICKS) {
                        open(options);
                    }
                }
            }
            case OPEN -> {
                swallowButtons(options);
                if (!canStay(mc, player)) {
                    drain();
                } else if (!use && !PetRules.isHeld(options.keyShift)) {
                    drain();
                    choose(player);
                }
            }
            case DRAIN -> {
                if (use || attack) {
                    swallowButtons(options);
                } else {
                    state = State.IDLE;
                }
            }
        }
    }

    private static void open(Options options) {
        for (KeyMapping mapping : options.keyMappings) {
            if (!CurioWheel.isMovement(mapping)) {
                mapping.setDown(false);
            }
        }
        pointerX = 0F;
        pointerY = 0F;
        pointerMoved = false;
        hearts = 0;
        mode = -1;
        state = State.OPEN;
        LOGGER.info("[PetWheel] open: {}", pet.getType());
        send("open", pet, 0);
    }

    /** Called by kubejs/client_scripts/petWheel.js with the answer to "open". */
    public static void receiveState(String uuid, int petHearts, int petMode) {
        if (pet != null && pet.getStringUUID().equals(uuid)) {
            hearts = petHearts;
            mode = petMode;
        }
    }

    static void send(String action, Entity attacker, int targetId) {
        CompoundTag data = new CompoundTag();
        data.putString("action", action);
        data.putString("uuid", attacker.getStringUUID());
        data.putInt("target", targetId);
        PacketDistributor.sendToServer(new SendDataFromClientPayload(CHANNEL, data));
    }

    /** A right click while the wheel is open: closes it without an order. */
    static void leave() {
        LOGGER.info("[PetWheel] left with a right click");
        drain();
    }

    /** Keeps both buttons away from the game until the player lets go of them. */
    static void drain() {
        state = State.DRAIN;
    }

    private static void swallowButtons(Options options) {
        PetRules.swallow(options.keyUse);
        PetRules.swallow(options.keyAttack);
    }

    static boolean canPlay(Minecraft mc, LocalPlayer player) {
        return mc.screen == null && mc.getOverlay() == null && mc.isWindowActive() && !mc.options.hideGui
                && player.isAlive() && !player.isSpectator() && !player.isSleeping();
    }

    private static boolean canStay(Minecraft mc, LocalPlayer player) {
        return canPlay(mc, player) && pet.isAlive() && pet.level() == player.level()
                && pet.distanceTo(player) <= KEEP_RANGE;
    }

    /** Picks what is highlighted, if anything is. */
    private static void choose(LocalPlayer player) {
        PetOption option = hovered();
        if (option == null || !option.isButton()) {
            LOGGER.info("[PetWheel] closed with nothing picked");
            return;
        }
        LOGGER.info("[PetWheel] pick {}: {}", option, pet.getType());
        if (option == PetOption.ATTACK) {
            PetAim.start(pet);
        } else {
            send(option.action, pet, 0);
            if (option == PetOption.WHISTLE) {
                player.playSound(WheelSounds.WHISTLE.get(), 1F, 1F);
            }
        }
    }

    /** What the pointer is on, or null until it first moves: it starts at the center, over the whistle. */
    static PetOption hovered() {
        if (!pointerMoved) {
            return null;
        }
        if (Math.hypot(pointerX, pointerY) < DEAD_ZONE) {
            return PetOption.WHISTLE;
        }
        double turn = (Math.atan2(pointerY, pointerX) + Math.PI / 2D) / (Math.PI * 2D);
        return PetOption.RING[Math.floorMod((int) Math.floor(turn * SLICES + 0.5D), SLICES)];
    }

    /** Moves the pointer by a mouse delta in GUI pixels, kept inside a circle. */
    public static void movePointer(double dx, double dy) {
        pointerX += (float) dx;
        pointerY += (float) dy;
        float length = (float) Math.hypot(pointerX, pointerY);
        if (length > CurioWheel.POINTER_LIMIT) {
            pointerX *= CurioWheel.POINTER_LIMIT / length;
            pointerY *= CurioWheel.POINTER_LIMIT / length;
        }
        pointerMoved |= length >= WAKE_DISTANCE;
    }

    /** True for keys that must not react while the wheel is open. */
    public static boolean blocks(KeyMapping mapping) {
        return isOpen() && !CurioWheel.isMovement(mapping);
    }
}
