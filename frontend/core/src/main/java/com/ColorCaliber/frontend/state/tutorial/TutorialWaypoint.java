package com.ColorCaliber.frontend.state.tutorial;

import com.ColorCaliber.frontend.entity.Player;
import com.ColorCaliber.frontend.grid.ColourGridArena;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;

/**
 * Glowing isometric floor waypoint marker used in the tutorial movement step.
 */
public class TutorialWaypoint {

    private final float worldX;
    private final float worldY;
    private boolean reached;
    private float pulseTimer;

    public TutorialWaypoint(float worldX, float worldY) {
        this.worldX = worldX;
        this.worldY = worldY;
        this.reached = false;
        this.pulseTimer = MathUtils.random(0f, MathUtils.PI2);
    }

    public void update(float delta, Player player) {
        pulseTimer += delta * 5f;
        if (reached || player == null) {
            return;
        }
        float dx = player.getCenterX() - worldX;
        float dy = (player.getY() + 4f) - worldY;
        if (dx * dx + dy * dy <= 34f * 34f) {
            reached = true;
        }
    }

    public void render(ShapeRenderer sr) {
        if (reached) {
            return;
        }
        float pulse = 0.78f + 0.22f * MathUtils.sin(pulseTimer);
        float hw = ColourGridArena.TILE_WIDTH * 0.48f * pulse;
        float hh = ColourGridArena.TILE_HEIGHT * 0.48f * pulse;

        sr.setColor(0.08f, 0.96f, 1.0f, 0.26f);
        sr.triangle(worldX, worldY + hh, worldX - hw, worldY, worldX + hw, worldY);
        sr.triangle(worldX, worldY - hh, worldX - hw, worldY, worldX + hw, worldY);

        sr.setColor(0.18f, 1.0f, 0.92f, 0.95f);
        sr.rectLine(worldX, worldY + hh, worldX + hw, worldY, 2.4f);
        sr.rectLine(worldX + hw, worldY, worldX, worldY - hh, 2.4f);
        sr.rectLine(worldX, worldY - hh, worldX - hw, worldY, 2.4f);
        sr.rectLine(worldX - hw, worldY, worldX, worldY + hh, 2.4f);

        float coreHw = hw * 0.35f;
        float coreHh = hh * 0.35f;
        sr.setColor(1.0f, 0.92f, 0.36f, 0.92f);
        sr.triangle(worldX, worldY + coreHh, worldX - coreHw, worldY, worldX + coreHw, worldY);
        sr.triangle(worldX, worldY - coreHh, worldX - coreHw, worldY, worldX + coreHw, worldY);
    }

    public boolean isReached() {
        return reached;
    }
}
