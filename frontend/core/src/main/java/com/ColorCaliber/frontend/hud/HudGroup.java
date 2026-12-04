package com.ColorCaliber.frontend.hud;

import com.badlogic.gdx.graphics.g2d.SpriteBatch;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Composite container widget that groups child {@link HudWidget} instances and
 * propagates update and render calls uniformly.
 */
public class HudGroup extends HudWidget {

    private final List<HudWidget> children = new ArrayList<HudWidget>();

    public HudGroup(float x, float y, float width, float height) {
        super(x, y, width, height);
    }

    public void addChild(HudWidget child) {
        if (child != null && !children.contains(child)) {
            children.add(child);
        }
    }

    public void removeChild(HudWidget child) {
        children.remove(child);
    }

    public void clearChildren() {
        children.clear();
    }

    public List<HudWidget> getChildren() {
        return Collections.unmodifiableList(children);
    }

    @Override
    public void update(float delta) {
        if (!visible) {
            return;
        }
        for (int i = 0; i < children.size(); i++) {
            HudWidget child = children.get(i);
            if (child.isVisible()) {
                child.update(delta);
            }
        }
    }

    @Override
    public void render(SpriteBatch batch) {
        if (!visible) {
            return;
        }
        for (int i = 0; i < children.size(); i++) {
            HudWidget child = children.get(i);
            if (child.isVisible()) {
                child.render(batch);
            }
        }
    }
}
