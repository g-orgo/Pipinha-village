package com.pipinha.skybound.stature.client;

import com.mojang.blaze3d.vertex.PoseStack;
import de.markusbordihn.easynpc.entity.easynpc.EasyNPC;
import java.util.Map;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.entity.Entity;
import net.neoforged.fml.ModList;

/**
 * How tall the player and the villagers look, in blocks from the feet to the top of the head.
 * Only the drawing changes: the scale attribute and the EasyNPC root scale would also resize the hitbox.
 */
public final class Stature {
    private static final boolean HAS_NPCS = ModList.get().isLoaded("easy_npc");

    private static final float PLAYER = 1.75F;
    /** By the name the villager presets carry. Haruna says Aiden is the largest person she has seen. */
    private static final Map<String, Float> VILLAGERS = Map.of(
            "dialog.npc.blacksmith.name", 2.14F, // Aiden
            "dialog.npc.carpenter.name", 2.10F, // Ace
            "dialog.npc.trader.name", 1.90F, // Carlos
            "dialog.npc.market.name", 1.85F, // Leon
            "dialog.npc.witch.name", 1.80F, // Evelyne
            "dialog.npc.banker.name", 1.70F, // Caroline
            "dialog.npc.librarian.name", 1.65F, // Veronica
            "dialog.npc.fisher.name", 1.60F, // Haruna
            "dialog.npc.shepherd.name", 1.50F); // Maria

    /** The player model is 32 pixels tall; the game draws players at 0.9375 of it, and EasyNPC at full size. */
    private static final float MODEL_HEIGHT = 2.0F;
    private static final float DRAWN_PLAYER_HEIGHT = MODEL_HEIGHT * 0.9375F;
    /** Where a seated body touches the seat; scaling around it keeps the body from sinking or floating. */
    private static final float SEAT_HEIGHT = 0.6F;

    private Stature() {
    }

    /** Called with the model upside down, before the renderer applies its own scale. */
    public static void scaleBody(Entity entity, PoseStack stack) {
        float factor = factor(entity);
        if (factor != 1.0F) {
            stack.translate(0.0F, -pivot(entity) * (1.0F - factor), 0.0F);
            stack.scale(factor, factor, factor);
        }
    }

    /** How far the top of the head moved, so that the name keeps its distance from it. */
    public static float nameTagOffset(Entity entity) {
        float factor = factor(entity);
        return factor == 1.0F ? 0.0F : (factor - 1.0F) * (drawnHeight(entity) - pivot(entity));
    }

    /** Blocks that one pixel of the player model takes in the world. */
    public static float playerPixel(AbstractClientPlayer player) {
        return DRAWN_PLAYER_HEIGHT / 32.0F * factor(player) * player.getScale();
    }

    private static float factor(Entity entity) {
        float wanted = wantedHeight(entity);
        return wanted <= 0.0F ? 1.0F : wanted / drawnHeight(entity);
    }

    /** Zero for whoever keeps the size they have. */
    private static float wantedHeight(Entity entity) {
        if (entity instanceof AbstractClientPlayer) {
            return PLAYER;
        }
        if (!HAS_NPCS || !(entity instanceof EasyNPC<?>)) {
            return 0.0F;
        }
        Component name = entity.getCustomName();
        return name != null && name.getContents() instanceof TranslatableContents contents
                ? VILLAGERS.getOrDefault(contents.getKey(), 0.0F) : 0.0F;
    }

    private static float drawnHeight(Entity entity) {
        if (entity instanceof AbstractClientPlayer) {
            return DRAWN_PLAYER_HEIGHT;
        }
        float rootScale = entity instanceof EasyNPC<?> npc && npc.getEasyNPCModelData() != null
                ? npc.getEasyNPCModelData().getModelRootData().scale().y() : 1.0F;
        return MODEL_HEIGHT * (rootScale > 0.0F ? rootScale : 1.0F);
    }

    private static float pivot(Entity entity) {
        return entity.isPassenger() ? SEAT_HEIGHT : 0.0F;
    }
}
