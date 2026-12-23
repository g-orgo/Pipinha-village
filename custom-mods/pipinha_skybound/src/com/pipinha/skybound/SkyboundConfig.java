package com.pipinha.skybound;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class SkyboundConfig {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.DoubleValue STIFFNESS;
    public static final ModConfigSpec.DoubleValue DAMPING;
    public static final ModConfigSpec.DoubleValue MAX_ACCELERATION;
    public static final ModConfigSpec.BooleanValue CONTRAPTION_CHUNK_LOADER_ENABLED;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        builder.push("skybound_anchor");
        STIFFNESS = builder.comment("How hard the ship is pulled back to level. Higher rights it faster.")
                .defineInRange("stiffness", 16.0, 0.0, 200.0);
        DAMPING = builder.comment("How much the wobble is braked. 2 * sqrt(stiffness) stops it without overshoot.")
                .defineInRange("damping", 8.0, 0.0, 40.0);
        MAX_ACCELERATION = builder.comment("Limit of the righting acceleration in rad/s^2, the same for light and heavy ships.")
                .defineInRange("max_acceleration", 5.0, 0.0, 100.0);
        builder.pop();
        builder.push("contraption_chunk_loader");
        CONTRAPTION_CHUNK_LOADER_ENABLED = builder
                .comment("Each active contraption keeps its chunks running with no player nearby. Many at once cost performance.")
                .define("enabled", true);
        builder.pop();
        SPEC = builder.build();
    }

    private SkyboundConfig() {
    }
}
