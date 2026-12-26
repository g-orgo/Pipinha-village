package com.pipinha.skybound.voidfog;

import com.pipinha.skybound.PipinhaSkybound;
import java.util.Locale;
import net.minecraft.network.chat.Component;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.common.TranslatableEnum;

/** Look of the void, chosen by each player: Mods menu or config/pipinha_skybound-client.toml. Client side only. */
public final class VoidFogConfig {
    static final ModConfigSpec.EnumValue<Style> STYLE;
    static final ModConfigSpec.EnumValue<Quality> QUALITY;
    private static final ModConfigSpec SPEC;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        builder.push("void_fog");
        STYLE = builder.comment("SMOKE is the sea of clouds, FOG is the flat and lighter layer.")
                .defineEnum("style", Style.SMOKE);
        QUALITY = builder.comment("Cost of the sea of clouds on the graphics card. FOG ignores it.")
                .defineEnum("quality", Quality.MEDIUM);
        builder.pop();
        SPEC = builder.build();
    }

    private VoidFogConfig() {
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
        LOW(3, 20), MEDIUM(2, 32), HIGH(2, 56);

        /** Screen pixels per smoke pixel, on each axis. */
        final int scale;
        /** Most points read along each ray. */
        final int steps;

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
