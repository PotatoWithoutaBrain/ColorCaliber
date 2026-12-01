package com.ColorCaliber.frontend.grid;

import com.badlogic.gdx.graphics.Color;

/**
 * Defines the types of Colour Grids and their visual colors.
 * Each grid type has a unique effect on gameplay.
 */
public enum GridType {
    NORMAL(new Color(0.16f, 0.17f, 0.22f, 1f), "Neutral Floor"),
    RED(new Color(0.88f, 0.18f, 0.22f, 1f), "Red Grid (Damage Hazard)"),
    LIGHT_PINK(new Color(0.98f, 0.74f, 0.82f, 1f), "Light Pink Telegraph (Early Warning)"),
    PINK(new Color(0.98f, 0.42f, 0.58f, 1f), "Pink Telegraph (Warning)"),
    BLUE(new Color(0.15f, 0.65f, 0.98f, 1f), "Blue Grid (+1 Point & Weapon Upgrade)"),
    DIAMOND(new Color(0.28f, 0.90f, 1.0f, 1f), "Diamond Tile (+100 Points)"),
    GREEN(new Color(0.18f, 0.80f, 0.44f, 1f), "Green Grid (Heal Zone)"),
    TEAL_HUB(new Color(0.16f, 0.78f, 0.72f, 1f), "Teal Safe Hub (Always Safe)"),
    YELLOW(new Color(0.95f, 0.77f, 0.06f, 1f), "Yellow Grid (Speed Boost)"),
    PURPLE(new Color(0.61f, 0.35f, 0.71f, 1f), "Purple Grid (Slow Field)");

    private final Color color;
    private final String description;

    GridType(Color color, String description) {
        this.color = color;
        this.description = description;
    }

    public Color getColor() {
        return color;
    }

    public String getDescription() {
        return description;
    }
}
