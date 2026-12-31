package com.pipinha.skybound;

import java.util.Locale;
import net.minecraft.network.chat.Component;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.common.TranslatableEnum;

/** Client settings chosen by each player: look of the void and moving along the rope. Client side only. */
public final class SkyboundClientConfig {
    public static final ModConfigSpec.BooleanValue MOVE_ON_ROPE;
    public static final ModConfigSpec.EnumValue<Style> STYLE;
    public static final ModConfigSpec.EnumValue<Quality> QUALITY;
    private static final ModConfigSpec SPEC;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        builder.push("void_fog");
        STYLE = builder.comment("SMOKE is the sea of clouds, FOG is the flat and lighter layer.")
                .defineEnum("style", Style.SMOKE);
        QUALITY = builder.comment("Cost of the sea of clouds on the graphics card. FOG ignores it.")
                .defineEnum("quality", Quality.MEDIUM);
        builder.pop();
        builder.push("hooks");
        MOVE_ON_ROPE = builder
                .comment("Hanging from two or more hooks, aim at one and hold W to slide closer or S to slide away."
                        + " Turn off to stop W and S from moving you along the rope.")
                .define("move_on_rope", true);
        builder.pop();
        SPEC = builder.build();
    }

    private SkyboundClientConfig() {
    }

    public static void register(ModContainer container) {
        container.registerConfig(ModConfig.Type.CLIENT, SPEC);
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
    }

    private static Component label(String setting, Enum<?> value) {
        return Component.translatable(PipinhaSkybound.ID + ".configuration." + setting + "."
                + value.name().toLowerCase(Locale.ROOT));
    }

    public enum Style implements TranslatableEnum {
        SMOKE, FOG;

        @Override
        public Component getTranslatedName() {
            return label("style", this);
        }
    }

    public enum Quality implements TranslatableEnum {
        LOW(3, 32), MEDIUM(2, 52), HIGH(2, 88);

        /** Screen pixels per smoke pixel, on each axis. */
        public final int scale;
        /** Most points read along each ray. */
        public final int steps;

        Quality(int scale, int steps) {
            this.scale = scale;
            this.steps = steps;
        }

        @Override
        public Component getTranslatedName() {
            return label("quality", this);
        }
    }
}
