package com.pipinha.society.morning.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.pipinha.society.morning.MorningReportPayload;
import com.pipinha.society.morning.MorningTimeline;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;

import java.util.ArrayList;
import java.util.List;

/** Same corner, box and typing speed as the other pack messages (Ember's Text API), which cannot scale on one axis. */
public final class MorningReportHud {

    private static final int LEFT = 6;
    private static final int TOP = 36;
    private static final int PADDING = 4;
    private static final int LINE_HEIGHT = 11;
    private static final int MAX_TEXT_WIDTH = 220;
    private static final int BACKGROUND = 0xAA000000;
    private static final int BORDER_TOP = 0xAAFFFFFF;
    private static final int BORDER_BOTTOM = 0xAA000000;

    private static MorningReportPayload report;
    private static int age;

    private MorningReportHud() {
    }

    public static void show(MorningReportPayload payload) {
        report = payload;
        age = 0;
    }

    public static void registerLayer(RegisterGuiLayersEvent event) {
        event.registerAboveAll(ResourceLocation.fromNamespaceAndPath("society", "morning_report"), MorningReportHud::render);
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        if (report == null) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || !minecraft.isPaused() && ++age >= MorningTimeline.totalTicks(report.hasTip())) {
            report = null;
        }
    }

    private static void render(GuiGraphics graphics, DeltaTracker delta) {
        Minecraft minecraft = Minecraft.getInstance();
        if (report == null || minecraft.options.hideGui) {
            return;
        }
        Font font = minecraft.font;
        float time = age + delta.getGameTimeDeltaPartialTick(false);
        int maxWidth = Math.min(MAX_TEXT_WIDTH, graphics.guiWidth() - 2 * (LEFT + PADDING));
        List<FormattedCharSequence> earnings = lines(font, maxWidth, report.earnings(), report.season());
        List<FormattedCharSequence> tip = lines(font, maxWidth, report.tip());

        // The box goes from one size to the other during the blink, so the text never leaves it.
        float blink = MorningTimeline.blink(time);
        int width = Math.round(Mth.lerp(blink, width(font, earnings), width(font, tip)));
        int height = Math.round(Mth.lerp(blink, height(earnings), height(tip)));
        box(graphics, LEFT, TOP, width + 2 * PADDING, height + 2 * PADDING);

        float scale = MorningTimeline.scaleY(time);
        if (scale <= 0F) {
            return;
        }
        boolean showsTip = MorningTimeline.showsTip(time);
        List<FormattedCharSequence> content = showsTip ? tip : earnings;
        PoseStack pose = graphics.pose();
        pose.pushPose();
        pose.translate(LEFT + PADDING, TOP + PADDING + height / 2F, 0F);
        pose.scale(1F, scale, 1F);
        pose.translate(0F, -height(content) / 2F, 0F);
        int[] typed = {showsTip ? Integer.MAX_VALUE : (int) time};
        for (int i = 0; i < content.size(); i++) {
            graphics.drawString(font, typed(content.get(i), typed), 0, i * LINE_HEIGHT, 0xFFFFFFFF);
        }
        pose.popPose();
    }

    private static List<FormattedCharSequence> lines(Font font, int maxWidth, Component... texts) {
        List<FormattedCharSequence> lines = new ArrayList<>();
        for (Component text : texts) {
            lines.addAll(font.split(text, maxWidth));
        }
        return lines;
    }

    private static int width(Font font, List<FormattedCharSequence> lines) {
        return lines.stream().mapToInt(font::width).max().orElse(0);
    }

    private static int height(List<FormattedCharSequence> lines) {
        return lines.size() * LINE_HEIGHT - (LINE_HEIGHT - 9);
    }

    /** Only the characters typed so far; the count is shared by the lines, one character per tick. */
    private static FormattedCharSequence typed(FormattedCharSequence line, int[] left) {
        int available = left[0];
        int[] count = {0};
        line.accept((index, style, codePoint) -> {
            count[0]++;
            return true;
        });
        left[0] = Math.max(0, available - count[0]);
        if (available >= count[0]) {
            return line;
        }
        return sink -> {
            int[] shown = {0};
            return line.accept((index, style, codePoint) -> shown[0]++ < available && sink.accept(index, style, codePoint));
        };
    }

    private static void box(GuiGraphics graphics, int x, int y, int width, int height) {
        graphics.fill(x, y, x + width, y + height, BACKGROUND);
        graphics.fill(x, y, x + width, y + 1, BORDER_TOP);
        graphics.fillGradient(x, y + 1, x + 1, y + height - 1, BORDER_TOP, BORDER_BOTTOM);
        graphics.fillGradient(x + width - 1, y + 1, x + width, y + height - 1, BORDER_TOP, BORDER_BOTTOM);
        graphics.fill(x, y + height - 1, x + width, y + height, BORDER_BOTTOM);
    }
}
