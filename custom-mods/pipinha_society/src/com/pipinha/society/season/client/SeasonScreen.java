package com.pipinha.society.season.client;

import com.pipinha.society.season.SeasonMath;
import com.pipinha.society.season.SeasonPlan;
import com.pipinha.society.season.SeasonRegion;
import com.pipinha.society.season.SeasonText;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import java.util.function.Consumer;

/** Region and season length of the world. Nothing changes until Done is pressed. */
public final class SeasonScreen extends Screen {

    private static final int WIDTH = 310;
    private static final int TOP = 48;
    private final Screen last;
    private final boolean inGame;
    private final Consumer<SeasonPlan> onDone;
    private SeasonPlan plan;

    public SeasonScreen(Screen last, SeasonPlan plan, boolean inGame, Consumer<SeasonPlan> onDone) {
        super(Component.translatable("pipinha.season.button"));
        this.last = last;
        this.plan = plan;
        this.inGame = inGame;
        this.onDone = onDone;
    }

    @Override
    protected void init() {
        int x = (width - WIDTH) / 2;
        addRenderableWidget(CycleButton.builder((SeasonRegion region) -> SeasonText.region(region))
                .withValues(SeasonRegion.values()).withInitialValue(plan.region())
                .create(x, TOP, WIDTH, 20, Component.translatable("pipinha.season.screen.region"), (button, region) -> {
                    // Rain and dry have their own scale, so the length starts from the default of the climate.
                    int days = region.tropical == plan.region().tropical ? plan.days() : region.defaultDays();
                    plan = SeasonPlan.of(region, days);
                    rebuildWidgets();
                }));
        addRenderableWidget(new LengthSlider(x, TOP + 24));
        int half = (WIDTH - 10) / 2;
        addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> {
            onDone.accept(plan);
            onClose();
        }).bounds(x, height - 28, half, 20).build());
        addRenderableWidget(Button.builder(CommonComponents.GUI_CANCEL, button -> onClose())
                .bounds(x + half + 10, height - 28, half, 20).build());
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(font, title, width / 2, 20, 0xFFFFFF);
        int y = TOP + 56;
        y = paragraph(graphics, "pipinha.season.region." + plan.region().id + ".desc", y);
        if (plan.region().tropical) {
            y = paragraph(graphics, "pipinha.season.screen.tropical_limit", y);
        }
        y = paragraph(graphics, "pipinha.season.screen.fixed", y);
        if (inGame) {
            paragraph(graphics, "pipinha.season.screen.keep", y);
        }
    }

    private int paragraph(GuiGraphics graphics, String key, int y) {
        for (FormattedCharSequence line : font.split(Component.translatable(key), WIDTH)) {
            graphics.drawCenteredString(font, line, width / 2, y, 0xA0A0A0);
            y += font.lineHeight + 1;
        }
        return y + 4;
    }

    @Override
    public void onClose() {
        minecraft.setScreen(last);
    }

    private final class LengthSlider extends AbstractSliderButton {

        private LengthSlider(int x, int y) {
            super(x, y, WIDTH, 20, Component.empty(),
                    (double) (plan.days() - SeasonPlan.MIN_DAYS) / (plan.region().maxDays() - SeasonPlan.MIN_DAYS));
            updateMessage();
        }

        @Override
        protected void updateMessage() {
            int days = plan.days();
            int weeks = days / SeasonMath.DAYS_PER_WEEK;
            Component length = days % SeasonMath.DAYS_PER_WEEK != 0 ? Component.translatable("pipinha.season.days", days)
                    : Component.translatable(weeks == 1 ? "pipinha.season.days_week" : "pipinha.season.days_weeks", days, weeks);
            setMessage(Component.translatable("pipinha.season.screen.length", length));
        }

        @Override
        protected void applyValue() {
            int range = plan.region().maxDays() - SeasonPlan.MIN_DAYS;
            plan = SeasonPlan.of(plan.region(), SeasonPlan.MIN_DAYS + (int) Math.round(value * range));
        }
    }
}
