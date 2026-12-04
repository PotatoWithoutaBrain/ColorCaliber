package com.ColorCaliber.frontend.hud;

import com.badlogic.gdx.graphics.g2d.SpriteBatch;

/**
 * Component base class in the Composite pattern for all HUD elements.
 */
public abstract class HudWidget {

    protected float x;
    protected float y;
    protected float width;
    protected float height;
    protected boolean visible = true;

    public HudWidget(float x, float y, float width, float height) {
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
    }

    public abstract void update(float delta);

    public abstract void render(SpriteBatch batch);

    public void setPosition(float x, float y) {
        this.x = x;
        this.y = y;
    }

    public void setSize(float width, float height) {
        this.width = width;
        this.height = height;
    }

    public float getX() {
        return x;
    }

    public float getY() {
        return y;
    }

    public float getWidth() {
        return width;
    }

    public float getHeight() {
        return height;
    }

    public boolean isVisible() {
        return visible;
    }

    public void setVisible(boolean visible) {
        this.visible = visible;
    }
}
