package com.ColorCaliber.frontend.hud;

import com.badlogic.gdx.graphics.g2d.SpriteBatch;

/**
 * State interface for managing distinct HUD presentation modes.
 */
public interface HudState {

    void enter(HudFacade context);

    void update(HudFacade context, float delta);

    void render(HudFacade context, SpriteBatch batch);

    void exit(HudFacade context);
}
