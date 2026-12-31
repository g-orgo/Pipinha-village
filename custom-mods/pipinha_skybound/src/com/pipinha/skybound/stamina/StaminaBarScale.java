package com.pipinha.skybound.stamina;

/** How much of the ten-icon stamina bar to draw when skills or vessels raise the maximum. */
public final class StaminaBarScale {
    private static final double ICONS = 10.0;

    private StaminaBarScale() {
    }

    /**
     * Value to draw out of {@code max}. The nine icons spent last are worth a tenth of {@code base}
     * each, as without any bonus; the first one spent holds its own tenth plus the whole bonus.
     */
    public static double shown(double value, double max, double base) {
        if (base <= 0.0 || max <= base) {
            return value;
        }
        double icon = base / ICONS;
        double others = base - icon;
        double icons = value <= others ? value / icon : ICONS - 1.0 + (value - others) / (max - others);
        return icons / ICONS * max;
    }
}
