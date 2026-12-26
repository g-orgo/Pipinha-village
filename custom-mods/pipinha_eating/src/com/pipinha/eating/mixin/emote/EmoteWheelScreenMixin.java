package com.pipinha.eating.mixin.emote;

import com.pipinha.eating.emote.EmoteWheel;
import java.util.List;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import punchymoves.client.emote.EmoteWheelScreen;
import punchymoves.client.ui.MenuText;

/**
 * The emote menu works like the other wheels of the pack and keeps its own look: releasing the key plays
 * the highlighted emote, the mouse wheel changes the page and a right click leaves without playing.
 */
@Mixin(value = EmoteWheelScreen.class, remap = false)
abstract class EmoteWheelScreenMixin extends Screen {

    @Shadow
    @Final
    private List<?> tiles;
    @Shadow
    private int page;

    /** Pointer of the last drawn frame, so the emote played is always the one shown highlighted. */
    @Unique
    private int pipinha$mouseX = -1;
    @Unique
    private int pipinha$mouseY = -1;

    private EmoteWheelScreenMixin(Component title) {
        super(title);
    }

    /** Clicks do nothing here, so the "<" and ">" buttons, the last two, go away; the mouse wheel replaces them. */
    @Inject(method = "init()V", at = @At("TAIL"))
    private void pipinha_eating$dropArrows(CallbackInfo ci) {
        EmoteWheel.opened();
        if (EmoteWheel.pages() > 1) {
            for (int i = 0; i < 2; i++) {
                tiles.remove(tiles.size() - 1);
                removeWidget(children().get(children().size() - 1));
            }
        }
    }

    @Inject(method = "render(Lnet/minecraft/client/gui/GuiGraphics;IIF)V", at = @At("HEAD"))
    private void pipinha_eating$trackPointer(GuiGraphics graphics, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        pipinha$mouseX = mouseX;
        pipinha$mouseY = mouseY;
        // A focused button is drawn as highlighted too; only the pointer may choose.
        if (getFocused() != null) {
            setFocused(null);
        }
    }

    @Inject(method = "render(Lnet/minecraft/client/gui/GuiGraphics;IIF)V", at = @At("TAIL"))
    private void pipinha_eating$drawHint(GuiGraphics graphics, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        KeyMapping key = EmoteWheel.key();
        if (key == null) {
            return;
        }
        String hint = Component.translatable(EmoteWheel.pages() > 1 ? "gui.pipinha_eating.emote_wheel.hint_pages"
                : "gui.pipinha_eating.emote_wheel.hint", key.getTranslatedKeyMessage()).getString();
        MenuText.drawString(graphics, font, hint, (width - MenuText.width(font, hint)) / 2, height - 12, 0xFFAAAAAA, false);
    }

    @Override
    public boolean keyReleased(int key, int scan, int modifiers) {
        if (!EmoteWheel.isKey(key, scan)) {
            return super.keyReleased(key, scan, modifiers);
        }
        // Leaving the game window releases every key as well; that must not play anything.
        Button picked = Minecraft.getInstance().isWindowActive() ? pipinha$hovered() : null;
        EmoteWheel.LOGGER.info("[EmoteWheel] release: page={} picked={}", page + 1,
                picked == null ? "none" : picked.getMessage().getString());
        if (picked == null) {
            onClose();
        } else {
            picked.onPress();
        }
        return true;
    }

    /** The button at the center only closes, so releasing there plays nothing. */
    @Unique
    private Button pipinha$hovered() {
        for (GuiEventListener child : children()) {
            if (child instanceof Button button && button.isMouseOver(pipinha$mouseX, pipinha$mouseY)) {
                return button;
            }
        }
        return null;
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        if (button == GLFW.GLFW_MOUSE_BUTTON_RIGHT) {
            EmoteWheel.LOGGER.info("[EmoteWheel] left with a right click");
            onClose();
        }
        return true;
    }

    @Override
    public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
        int pages = EmoteWheel.pages();
        if (scrollY != 0D && pages > 1) {
            page = Math.floorMod(page + (scrollY > 0D ? -1 : 1), pages);
            rebuildWidgets();
        }
        return true;
    }
}
