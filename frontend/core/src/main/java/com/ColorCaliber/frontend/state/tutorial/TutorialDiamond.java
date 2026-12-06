package com.ColorCaliber.frontend.state.tutorial;

import com.ColorCaliber.frontend.entity.Player;
import com.ColorCaliber.frontend.grid.ColourGridArena;
import com.ColorCaliber.frontend.manager.AssetManager;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;

/**
 * Practice Blue Diamond pickup spawned in the tutorial without affecting round progression.
 */
public class TutorialDiamond {

    private final float worldX;
    private final float worldY;
    private boolean collected;
    private float bobTimer;

    public TutorialDiamond(float worldX, float worldY) {
        this.worldX = worldX;
        this.worldY = worldY;
        this.collected = false;
        this.bobTimer = MathUtils.random(0f, MathUtils.PI2);
    }

    public boolean updateAndCheckCollect(float delta, Player player) {
        bobTimer += delta * 4.5f;
        if (collected || player == null) {
            return false;
        }
        float dx = player.getCenterX() - worldX;
        float dy = (player.getY() + 4f) - worldY;
        if (dx * dx + dy * dy <= 34f * 34f) {
            collected = true;
            return true;
        }
        return false;
    }

    public void renderShape(ShapeRenderer sr) {
        if (collected) {
            return;
        }
        float pulse = 0.85f + 0.15f * MathUtils.sin(bobTimer);
        float hw = ColourGridArena.TILE_WIDTH * 0.44f * pulse;
        float hh = ColourGridArena.TILE_HEIGHT * 0.44f * pulse;
        sr.setColor(0.18f, 0.88f, 1.0f, 0.32f);
        sr.triangle(worldX, worldY + hh, worldX - hw, worldY, worldX + hw, worldY);
        sr.triangle(worldX, worldY - hh, worldX - hw, worldY, worldX + hw, worldY);
    }

    public void renderSprite(SpriteBatch batch) {
        if (collected) {
            return;
        }
        TextureRegion diamond = AssetManager.getInstance().getBlueDiamondRegion();
        if (diamond == null) {
            return;
        }
        float bobY = MathUtils.sin(bobTimer) * 4f;
        float drawW = AssetManager.DIAMOND_W * 1.4f;
        float drawH = AssetManager.DIAMOND_H * 1.4f;
        batch.setColor(Color.WHITE);
        batch.draw(diamond, worldX - drawW * 0.5f, worldY - 4f + bobY, drawW, drawH);
    }

    public boolean isCollected() {
        return collected;
    }
}
