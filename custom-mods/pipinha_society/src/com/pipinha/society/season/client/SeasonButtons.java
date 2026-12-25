package com.pipinha.society.season.client;

import com.pipinha.society.season.SeasonPlans;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Difficulty;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;

import java.lang.ref.WeakReference;

/**
 * Calendar button at the end of the difficulty row, after the hostile mobs one
 * (kubejs/startup_scripts/hostileSpawnToggle.js): in the options of a singleplayer world and on the create world screen.
 */
public final class SeasonButtons {

    private static final int GAP = 4;
    private static CalendarButton button;
    private static WeakReference<Screen> screenOfButton = new WeakReference<>(null);
    private static WeakReference<Screen> createScreen = new WeakReference<>(null);

    private SeasonButtons() {
    }

    @SubscribeEvent
    public static void onInit(ScreenEvent.Init.Post event) {
        Screen screen = event.getScreen();
        IntegratedServer server = Minecraft.getInstance().getSingleplayerServer();
        if (screen instanceof CreateWorldScreen) {
            if (createScreen.get() != screen) {
                createScreen = new WeakReference<>(screen);
                SeasonPlans.setPending(null);
            }
            add(event, () -> new SeasonScreen(screen, SeasonPlans.pending(), false, SeasonPlans::setPending));
        } else if (screen instanceof OptionsScreen && server != null && Minecraft.getInstance().level != null) {
            add(event, () -> new SeasonScreen(screen, SeasonPlans.current(), true,
                    plan -> server.execute(() -> SeasonPlans.apply(server, plan))));
        }
    }

    private static void add(ScreenEvent.Init.Post event, java.util.function.Supplier<Screen> target) {
        button = new CalendarButton(press -> Minecraft.getInstance().setScreen(target.get()));
        screenOfButton = new WeakReference<>(event.getScreen());
        event.addListener(button);
    }

    /** The row is laid out by other code and the create world tabs swap their widgets, so the button follows it. */
    @SubscribeEvent
    public static void onRender(ScreenEvent.Render.Pre event) {
        Screen screen = event.getScreen();
        if (button == null || screenOfButton.get() != screen) {
            return;
        }
        AbstractWidget difficulty = null;
        for (GuiEventListener child : screen.children()) {
            if (child instanceof CycleButton<?> cycle && cycle.getValue() instanceof Difficulty) {
                difficulty = cycle;
            }
        }
        button.visible = difficulty != null;
        if (difficulty == null) {
            return;
        }
        int right = difficulty.getRight();
        for (GuiEventListener child : screen.children()) {
            if (child instanceof AbstractWidget widget && widget != button && widget.visible
                    && widget.getY() == difficulty.getY()) {
                right = Math.max(right, widget.getRight());
            }
        }
        button.setPosition(right + GAP, difficulty.getY());
        clearOverlap(screen);
    }

    /** Other mods pin their icon button to a fixed spot (MidnightLib does), so one under the calendar goes to the next row. */
    private static void clearOverlap(Screen screen) {
        for (GuiEventListener child : screen.children()) {
            if (child instanceof AbstractWidget widget && widget != button && widget.visible
                    && widget.getWidth() <= button.getWidth()
                    && widget.getX() < button.getRight() && widget.getRight() > button.getX()
                    && widget.getY() < button.getBottom() && widget.getBottom() > button.getY()) {
                widget.setY(nextRow(screen, widget));
            }
        }
    }

    private static int nextRow(Screen screen, AbstractWidget moved) {
        int next = Integer.MAX_VALUE;
        for (GuiEventListener child : screen.children()) {
            if (child instanceof AbstractWidget widget && widget != moved && widget.visible
                    && widget.getY() >= button.getBottom()) {
                next = Math.min(next, widget.getY());
            }
        }
        return next == Integer.MAX_VALUE ? button.getBottom() + GAP : next;
    }

    private static final class CalendarButton extends Button {

        private static final ResourceLocation ICON =
                ResourceLocation.fromNamespaceAndPath("sereneseasons", "textures/item/calendar_00.png");

        private CalendarButton(OnPress onPress) {
            super(0, 0, 20, 20, Component.translatable("pipinha.season.button"), onPress, DEFAULT_NARRATION);
            setTooltip(Tooltip.create(getMessage()));
        }

        @Override
        public void renderString(GuiGraphics graphics, Font font, int color) {
            graphics.blit(ICON, getX() + 2, getY() + 2, 0, 0, 16, 16, 16, 16);
        }
    }
}
