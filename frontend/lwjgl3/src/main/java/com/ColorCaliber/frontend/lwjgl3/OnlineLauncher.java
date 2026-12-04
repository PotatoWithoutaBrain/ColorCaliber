package com.ColorCaliber.frontend.lwjgl3;

import com.ColorCaliber.frontend.OnlineMain;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;

/**
 * Dedicated launcher for running ColorCaliber with Backend Online Leaderboard & Synthwave Menu
 * without modifying Lwjgl3Launcher.java.
 */
public class OnlineLauncher {

    public static void main(String[] args) {
        if (StartupHelper.startNewJvmIfRequired()) return;
        new Lwjgl3Application(new OnlineMain(), getDefaultConfiguration());
    }

    private static Lwjgl3ApplicationConfiguration getDefaultConfiguration() {
        Lwjgl3ApplicationConfiguration configuration = new Lwjgl3ApplicationConfiguration();
        configuration.setTitle("ColorCaliber - Online Synthwave Edition");
        configuration.useVsync(true);
        configuration.setForegroundFPS(0);
        configuration.setWindowedMode(1280, 720);
        configuration.setWindowIcon("libgdx128.png", "libgdx64.png", "libgdx32.png", "libgdx16.png");
        return configuration;
    }
}
