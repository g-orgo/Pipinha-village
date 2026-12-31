package com.pipinha.skybound.hook.client;

import com.oe.rehooked.entities.hook.HookEntity;
import com.pipinha.skybound.hook.Hanging;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.level.LevelEvent;

/** Client events of {@link HangAnimator}, and the second hand shown as taken in first person and on the hotbar. */
public final class HangingClient {
    private static final int TAKEN = 0xB0101010;

    private HangingClient() {
    }

    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() && event.getEntity() instanceof HookEntity hook) {
            HangAnimator.track(hook);
        }
    }

    @SubscribeEvent
    public static void onLeave(EntityLeaveLevelEvent event) {
        if (event.getLevel().isClientSide() && event.getEntity() instanceof HookEntity hook) {
            HangAnimator.untrack(hook);
        }
    }

    @SubscribeEvent
    public static void onUnload(LevelEvent.Unload event) {
        if (event.getLevel().isClientSide()) {
            HangAnimator.forget(event.getLevel());
        }
    }

    @SubscribeEvent
    public static void onFrame(RenderFrameEvent.Pre event) {
        HangAnimator.setInGui(false);
    }

    @SubscribeEvent
    public static void onGui(RenderGuiEvent.Pre event) {
        HangAnimator.setInGui(true);
    }

    @SubscribeEvent
    public static void onScreen(ScreenEvent.Render.Pre event) {
        HangAnimator.setInGui(true);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onRenderHand(RenderHandEvent event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (event.getHand() == InteractionHand.OFF_HAND && player != null && Hanging.isHanging(player)) {
            event.setCanceled(true);
        }
    }

    /** The place of the item is the one of Gui.renderItemHotbar. */
    @SubscribeEvent
    public static void onHotbar(RenderGuiLayerEvent.Post event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (!event.getName().equals(VanillaGuiLayers.HOTBAR) || player == null || player.isSpectator()
                || player.getOffhandItem().isEmpty() || !Hanging.isHanging(player)) {
            return;
        }
        GuiGraphics graphics = event.getGuiGraphics();
        int middle = graphics.guiWidth() / 2;
        int x = player.getMainArm() == HumanoidArm.RIGHT ? middle - 91 - 26 : middle + 91 + 10;
        int y = graphics.guiHeight() - 19;
        graphics.fill(RenderType.guiOverlay(), x, y, x + 16, y + 16, TAKEN);
    }
}
